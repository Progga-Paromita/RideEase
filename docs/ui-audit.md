# RideEase UI Audit

Audit of all 25 Thymeleaf templates and `static/css/app.css` prior to the visual and copy overhaul.

## Cross-Cutting Issues
1. **Inline styles everywhere**: 135+ `style="..."` attributes scattered across HTML templates instead of design-token CSS classes.
2. **AI-style filler copy & subtitles**: 68 `.subtitle` blocks placed beneath nearly every page heading and card title (e.g., *"Where would you like to travel today?"*, *"Keep your contact details up to date"*, *"Live snapshot of RideEase..."*, *"Great job!"*, *"Thank you for riding!"*).
3. **One repeated layout**: Almost every page reuses `.card` inside `.container` or `.container-narrow` (Profile looks identical to Login; Prices looks identical to Register; Dashboard, Driver Home, and Earnings all use identical `.stat-card` grids).
4. **Generic template styling**: Glassmorphic header (`backdrop-filter: blur`), teal radial-gradient hero, rainbow status badges (`badge-info`, `badge-warning`, `badge-success`, `badge-danger`), uniform border-radius, and full-width colored flash banners instead of a quiet auto-dismiss toast.
5. **No real app shell**: Admin and Driver areas use the same flat top bar as public pages instead of a dedicated sidebar shell with user initials and clear active states.
6. **Over-broad Admin Users table**: `/admin/users` dumps every account into a standalone page and menu item instead of offering targeted pause/reactivate lookup by email or phone.

## Page-by-Page Findings
- **`/` (`home.html`)**: 20 inline styles, 14 subtitles, generic teal gradient banner, 4-card metrics row, 3 identical icon-box cards, and verbose paragraphs instead of a focused editorial hero, 3-step label row, and dark stats band.
- **`/login`, `/register`, `/register/driver`**: Centered narrow box on a blank page; driver registration lacks clear Personal / Vehicle / Documents grouping.
- **`/passenger/home`, `/passenger/book`**: Booking form is single-column with a buried preview box instead of a two-column booking form (selectable vehicle tiles) + sticky live summary panel.
- **`/passenger/track/{id}`**: Horizontal pill bar in a generic card instead of a vertical stage timeline paired beside driver/vehicle details and a quiet outlined Cancel button.
- **`/passenger/trips`**: No filter tabs (`All`, `Completed`, `Cancelled`); rainbow badges on every row; desktop table does not stack cleanly on mobile.
- **`/passenger/favorites`**: Two side-by-side `.card` boxes instead of an inline add row above flat list rows.
- **`/passenger/profile`**: Single centered `.card` identical to `/login` instead of a settings-style two-column layout with initials avatar and flat grouped sections.
- **`/driver/home`, `/driver/requests`, `/driver/trip/{id}`, `/driver/earnings`, `/driver/profile`**: Repeated `.stat-card` and `.card` boxes, exclamation marks, and no left sidebar shell.
- **`/admin/dashboard`, `/admin/drivers`, `/admin/prices`, `/admin/places`, `/admin/complaints`**: Repeated stat cards instead of a dark stats band + chart + "Needs attention" list; no table search fields on Drivers/Places; Prices not grouped into Bike vs Car; `/admin/users` needs removal in favor of compact email/phone account lookup.
- **`/error` (`error/friendly-error.html`)**: Generic centered box with inline styles instead of a composed minimal error state.
