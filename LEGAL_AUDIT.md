# LEGAL_AUDIT.md - RAY OS Desktop

## Status
Draft generated during implementation audit. **Requires professional legal review. Not legal advice. Not a claim of compliance.**

## Documents Created
- End User License Agreement (in-app)
- Terms of Service (in-app)
- Privacy Policy (in-app)
- Permissions and Data Collection Disclosure (in-app)
- Software Warranty Disclaimer (in-app)
- Limitation of Liability (in-app)
- Acceptable Use Policy (in-app)
- Copyright and Intellectual Property Policy (in-app)
- Third-Party Software Notices (in-app)
- Open-Source Licenses and Attributions (in-app)
- Security and Vulnerability Disclosure Policy (in-app)
- Software Update Policy (in-app)
- Data Retention and Deletion Policy (in-app)
- User Support and Complaints Policy (in-app)

## Data Processing Identified (code audit baseline)
- **Device/display information**: read locally for System Information/Display settings (resolution, density, refresh rate, Android version, model). No transmission implemented.
- **Network state**: Wi-Fi/network connectivity status read locally for status/settings. No transmission implemented.
- **Installed applications**: queried locally via PackageManager for launcher/app management. No transmission implemented.
- **Local preferences**: stored in SharedPreferences (wallpaper, taskbar, wizard completion, legal acceptance timestamp/version). Stored on-device only.
- **Files/media**: File Explorer accesses user-selected/allowed storage via Android APIs/SAF/MediaStore where implemented. No transmission implemented.
- **Notifications**: only if user grants notification access; displayed locally. No transmission implemented.
- **Location/weather**: optional; only if explicitly implemented and permission granted. No background location.
- **Diagnostics/crash/analytics**: none implemented by default. **Audit any future SDK additions.**

## Permissions Used / Planned
- `RECEIVE_BOOT_COMPLETED` - optional boot/start behavior (user-controlled where possible).
- `ACCESS_NETWORK_STATE` - display network status.
- `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` (only if supported/needed) - Wi-Fi status/control handoff; verify before adding.
- `QUERY_ALL_PACKAGES` or launcher queries - app discovery; use least-privilege queries where possible.
- Storage/media/read permissions as required by scoped storage/SAF flows - file access.
- Notification access permissions only if user enables notification mirroring.

## External Services
- None identified in current baseline. Any future weather/update/external URL features must be disclosed and audited.

## Missing Business/Legal Information (placeholders required)
- Registered legal entity/company name: Sneezer Ray (developer identity; no registered company information provided)
- Registered business address: No public physical mailing address provided
- Support email/contact: sneezerray@gmail.com
- Privacy contact/DPO: sneezerray@gmail.com
- Company registration number: Not provided
- Legal representative: Not provided
- Effective date/jurisdiction details: Requires qualified legal review

## Legal Assumptions / Risks
- Kenya Data Protection Act, 2019 and consumer protection requirements should be reviewed by qualified counsel.
- Android TV permission behavior varies by OEM/OS version; disclosures must match actual runtime behavior.
- File access and app discovery can be sensitive; minimize collection and clearly disclose.
- No warranty/compliance/certification claims are made.

## Items Requiring Professional Legal Review
- All legal documents for enforceability and jurisdiction-specific accuracy.
- Privacy policy accuracy against final data flows.
- Permission disclosures and consent UX.
- Third-party/open-source license completeness.
- Child/minor, consumer, and accessibility disclosures as applicable.
