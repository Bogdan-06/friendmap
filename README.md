# FriendMap

FriendMap is a small Android app for seeing where your friends are when they choose to share their live location.

It has accounts, usernames, friend requests, live location sharing, map markers, refresh requests, and push notifications. Location sharing is optional, and it can be turned off or set to expire after a short amount of time.

## What it does

- Add friends by username
- Accept or decline friend requests
- Share your live location only when you want to
- See live friends on Google Maps
- Ask a friend to refresh their location
- Get notifications for friend requests, accepted friends, and refresh requests

## Running it locally

This project needs a few private setup files that are not included on GitHub.

1. Open the project in Android Studio.
2. Add your Firebase Android config file at `app/google-services.json`.
3. Add your Google Maps key to `local.properties`:

```properties
MAPS_API_KEY=your_maps_api_key_here
```

4. Build and run the app from Android Studio.

## Backend

The Firebase Cloud Functions live in the `functions` folder. They send push notifications and handle refresh requests.

To install the function dependencies:

```bash
cd functions
npm install
```

To deploy the backend:

```bash
firebase deploy --only functions
```

## Notes

This is a personal project and still a work in progress. The main goal is to make a simple friend map that feels useful without making location sharing confusing.
