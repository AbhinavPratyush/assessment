/gsd-quick Add our organisation logo and a watermark to the app and the PDF report.

ASSETS (already in the project folder, copy them into the app, do not redraw or recolour them):
- org-logo.png : transparent logo, for light backgrounds (main logo).
- org-logo-white-bg.png : same logo on solid white, use if a place cannot show transparency.
- org-logo-small.png : 256px wide, for the navbar, favicon source and email header.
- org-logo-watermark.png : the logo pre-faded to 10% opacity, for the PDF background watermark.
Copy them to the frontend public/branding/ folder and the backend resources branding/ folder (or follow the project's existing static-asset convention). Keep the original file names. Never stretch or crop: always keep the aspect ratio.

WHERE THE LOGO GOES
1. Frontend: navbar/header on every page, the landing page, the login and registration pages (the admin login too), and the browser tab icon (generate a favicon from org-logo-small.png). Add alt text "Organisation logo". Keep the current layout, colours and spacing: only place the logo into the existing header area.
2. PDF report: replace the placeholder "[School / Organisation logo here]" on the cover with org-logo.png (about 120px tall, centred). Put org-logo-small.png in the footer next to the organisation name placeholder. Do this in the English and the Hindi pages.
3. Emails (OTP and report email): org-logo-small.png at the top of the HTML email, embedded inline (CID) so it shows without "load images".

WATERMARK (PDF report only)
- Show org-logo-watermark.png once, centred on EVERY page of the PDF, behind all content, about 60% of the page width. Use a position:fixed element that repeats on every page in the PDF renderer (OpenHTMLtoPDF/OpenPDF), or the renderer's own page-background method. The PNG is already faded, so do not rely on CSS opacity (the PDF renderer may ignore it).
- It must never hide or reduce readability of text, charts or tables, must not break page layout, and must not create extra blank pages.
- Not on the on-screen app pages, only in the PDF.

CONFIGURATION
- Put the logo and watermark paths in config (for example branding.logo, branding.logo-small, branding.watermark, branding.org-name in application.yml) so a school can later replace them without code changes. If a file is missing, the app and the PDF must still work (skip the logo, no crash).
- Do not hardcode the organisation name in templates; read it from branding.org-name (leave it as a placeholder I can fill).

CHECKS BEFORE YOU FINISH
1. Generate a sample PDF in EN, HI and BOTH. Render pages to images and look at them: logo on cover, footer logo, watermark on every page, text fully readable, Devanagari still renders.
2. Confirm the PDF file size did not grow by more than about 1 MB.
3. Confirm the logo is not distorted on a phone-width screen and a desktop screen.
4. Run the existing tests and the build.
5. Tell me exactly which files you changed.
