# BookSaloon admin panel

For admins only. Other roles can log in but see no features yet.

React 19, TypeScript, Vite, React Router, TanStack Query, Zod, Tailwind CSS and daisyUI.

```
npm install
npm run dev      # http://localhost:5173
npm run build    # type-check and build into dist/
npm run lint
```

Start the backend first (`backend/onboarding-service`, port 8081). To change the API address or
turn on Google login, copy `.env.example` to `.env.local`.

- `src/lib/api.ts`: every backend call goes through `api()`. It adds the access token, refreshes
  it when it expires, and checks responses with Zod.
- `src/admin`: the admin pages, their backend calls (`queries.ts`) and data formats (`schemas.ts`).
- `src/auth`: login calls and the saved session.
- `src/lib/theme.ts`: light, dark and every daisyUI theme, saved in the browser. Our own themes, `salon` and
  `salon-night`, are in `src/index.css`.
- `src/router.tsx`: all pages.
