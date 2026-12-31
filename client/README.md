# EngTeach client

This React + TypeScript/Vite shell implements onboarding against the versioned profile API.

```bash
npm install
VITE_API_BASE_URL=http://localhost:8080 npm run dev
```

The identity token is read from `localStorage.engteach.identityToken`. Provider credentials and
server environment variables are never part of the client configuration. Microphone permission is
not requested during onboarding; learners can skip it and continue with typed practice. Typed
answer drafts are retained in local storage when feedback is unavailable.
