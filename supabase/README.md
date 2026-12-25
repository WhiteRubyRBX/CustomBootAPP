# Supabase backend

This folder contains the database migration history for CustomBootAPP.

## Current structure

- `profiles`: public profile fields only; no email or authentication secrets.
- `publications`: metadata for MRC files, ownership, publication and moderation status.
- `support_tickets` and `support_messages`: user-to-admin support conversations.
- `admin_audit_log`: records privileged administrative actions.
- Storage bucket `mrc-publications`: private bucket for MRC files.

## Security model

- Row Level Security is enabled on every public application table.
- Users can manage only their own profile and publications.
- Published publications and their corresponding files are readable by the public.
- Support conversations are visible only to their owner and administrators.
- Administrative authorization is read from server-managed `app_metadata.role`, never from editable user metadata.
- The only account eligible for the administrator role is the Google-authenticated, email-confirmed account `whiterubyrbx@gmail.com`.
- The auth trigger creates profile rows and synchronizes the administrator role.

## Upload convention

Store each file at `<auth-user-uuid>/<random-file-uuid>.mrc` in `mrc-publications`.
The current bucket limit is 50 MiB per object. The app must enforce the same limit before upload.

## Cost and deployment notes

This backend is intended to run on the existing Supabase Free organization. Do not enable paid add-ons, upgrade the organization, or create another project without the owner's explicit approval. Free quotas apply; monitor database size, file storage, and egress.

## Not implemented yet

- Google provider credentials and redirect configuration in Supabase Auth.
- Android Supabase SDK integration.
- Edge Functions for privileged account deletion, moderation workflows, and audited admin actions.
- App screens for publication browsing and support.
- Automated integration tests and a verified Android build.
