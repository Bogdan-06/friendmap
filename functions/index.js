const admin = require("firebase-admin");
const {setGlobalOptions} = require("firebase-functions/v2");
const {onDocumentCreated} = require("firebase-functions/v2/firestore");
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const logger = require("firebase-functions/logger");

admin.initializeApp();

setGlobalOptions({maxInstances: 10});

const db = admin.firestore();

function asStringMap(payload = {}) {
  return Object.fromEntries(
      Object.entries(payload)
          .filter(([, value]) => value !== undefined && value !== null)
          .map(([key, value]) => [key, String(value)]),
  );
}

function displayName(value, fallback = "Friend") {
  if (typeof value !== "string") return fallback;

  const trimmed = value.trim();
  return trimmed || fallback;
}

async function sendAppMessage({
  token,
  type,
  title,
  body,
  data = {},
  ttlMs = 60 * 60 * 1000,
}) {
  return admin.messaging().send({
    token,
    data: asStringMap({
      type,
      title,
      body,
      ...data,
    }),
    android: {
      priority: "high",
      ttl: ttlMs,
    },
  });
}

async function sendToUser(userId, message, context = {}) {
  if (!userId) {
    return false;
  }

  const userDoc = await db.collection("users").doc(userId).get();
  if (!userDoc.exists) {
    logger.info("Skipped notification because user profile was missing", {
      userId,
      ...context,
    });
    return false;
  }

  const userData = userDoc.data() || {};
  if (!userData.fcmToken) {
    logger.info("Skipped notification because user had no FCM token", {
      userId,
      ...context,
    });
    return false;
  }

  try {
    await sendAppMessage({
      token: userData.fcmToken,
      ...message,
    });

    logger.info("Notification sent", {
      userId,
      type: message.type,
      ...context,
    });
    return true;
  } catch (error) {
    logger.error("Notification send failed", {
      userId,
      type: message.type,
      ...context,
      error: error instanceof Error ? error.message : String(error),
    });
    return false;
  }
}

exports.requestLocationRefresh = onCall(async (request) => {
  const requesterUid = request.auth?.uid;
  const targetUid = request.data?.targetUid;

  if (!requesterUid) {
    throw new HttpsError("unauthenticated", "You must be signed in.");
  }

  if (typeof targetUid !== "string" || targetUid.trim() === "") {
    throw new HttpsError("invalid-argument", "A target user is required.");
  }

  if (requesterUid === targetUid) {
    throw new HttpsError(
        "invalid-argument",
        "You cannot refresh your own location.",
    );
  }

  const requesterFriendRef = db
      .collection("users")
      .doc(requesterUid)
      .collection("friends")
      .doc(targetUid);

  const targetFriendRef = db
      .collection("users")
      .doc(targetUid)
      .collection("friends")
      .doc(requesterUid);

  const [requesterFriendDoc, targetFriendDoc, targetUserDoc, requesterUserDoc] =
    await Promise.all([
      requesterFriendRef.get(),
      targetFriendRef.get(),
      db.collection("users").doc(targetUid).get(),
      db.collection("users").doc(requesterUid).get(),
    ]);

  if (!requesterFriendDoc.exists || !targetFriendDoc.exists) {
    throw new HttpsError(
        "permission-denied",
        "You can only refresh the location of confirmed friends.",
    );
  }

  if (!targetUserDoc.exists) {
    throw new HttpsError("not-found", "Friend profile not found.");
  }

  const targetUser = targetUserDoc.data() || {};
  const sharingUntil = Number(targetUser.sharingUntil || 0);
  const sharingActive = Boolean(targetUser.sharingEnabled) &&
    (sharingUntil === 0 || sharingUntil > Date.now());

  if (!sharingActive) {
    throw new HttpsError(
        "failed-precondition",
        "This friend is not sharing live location right now.",
    );
  }

  if (!targetUser.fcmToken) {
    throw new HttpsError(
        "failed-precondition",
        "This friend cannot receive refresh requests yet.",
    );
  }

  const requesterName = displayName(
      requesterUserDoc.data()?.username,
      "A friend",
  );

  try {
    await sendAppMessage({
      token: targetUser.fcmToken,
      type: "refresh_location",
      title: "Refresh request",
      body: `${requesterName} asked you to refresh your live location.`,
      ttlMs: 60 * 1000,
      data: {
        requesterUid,
        requesterUsername: requesterName,
        requestedAt: Date.now(),
        openTab: "map",
      },
    });

    logger.info("Sent refresh request", {
      requesterUid,
      targetUid,
    });

    return {
      ok: true,
      message: "Refresh request sent.",
    };
  } catch (error) {
    logger.error("Failed to send refresh request", {
      requesterUid,
      targetUid,
      error: error instanceof Error ? error.message : String(error),
    });

    throw new HttpsError(
        "internal",
        "Could not send the refresh request right now.",
    );
  }
});

exports.notifyOnFriendRequest = onDocumentCreated(
    "friend_requests/{requestId}",
    async (event) => {
      const snapshot = event.data;
      if (!snapshot) return;

      const request = snapshot.data() || {};
      const toUid = request.toUid;
      if (!toUid) return;

      const fromUsername = displayName(request.fromUsername, "A friend");

      await sendToUser(
          toUid,
          {
            type: "friend_request",
            title: "New friend request",
            body: `${fromUsername} wants to add you on FriendMap.`,
            data: {
              requestId: event.params.requestId,
              fromUid: request.fromUid,
              fromUsername,
              openTab: "requests",
            },
          },
          {
            requestId: event.params.requestId,
            fromUid: request.fromUid,
          },
      );
    },
);

exports.notifyOnFriendConnected = onDocumentCreated(
    "users/{userId}/friends/{friendUid}",
    async (event) => {
      const snapshot = event.data;
      if (!snapshot) return;

      const friend = snapshot.data() || {};
      const friendName = displayName(friend.username, "your new friend");

      await sendToUser(
          event.params.userId,
          {
            type: "friend_connected",
            title: "Friend added",
            body: `You and ${friendName} are now connected.`,
            data: {
              friendUid: event.params.friendUid,
              friendUsername: friendName,
              openTab: "friends",
            },
          },
          {
            friendUid: event.params.friendUid,
          },
      );
    },
);

exports.notifyOnRefreshFallback = onDocumentCreated(
    "location_refresh_requests/{requestId}",
    async (event) => {
      const snapshot = event.data;
      if (!snapshot) return;

      const request = snapshot.data() || {};
      const targetUid = request.targetUid;
      if (!targetUid) return;

      const requesterName = displayName(request.requesterUsername, "A friend");

      await sendToUser(
          targetUid,
          {
            type: "refresh_location",
            title: "Refresh request",
            body: `${requesterName} asked you to refresh your live location.`,
            ttlMs: 60 * 1000,
            data: {
              requestId: event.params.requestId,
              requesterUid: request.requesterUid,
              requesterUsername: requesterName,
              requestedAt: request.createdAt || Date.now(),
              openTab: "map",
            },
          },
          {
            requestId: event.params.requestId,
            requesterUid: request.requesterUid,
          },
      );
    },
);
