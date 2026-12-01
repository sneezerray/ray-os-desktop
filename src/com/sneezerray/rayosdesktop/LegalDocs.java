package com.sneezerray.rayosdesktop;

import java.util.LinkedHashMap;
import java.util.Map;

public final class LegalDocs {
    public static final String DEVELOPER = "Sneezer Ray";
    public static final String CONTACT = "sneezerray@gmail.com";
    public static final String PRODUCT = "RAY OS Desktop";
    public static final String ADDRESS_NOTE = "No public physical mailing address is provided.";

    public static final String[] DOC_NAMES = {
            "End User License Agreement",
            "Terms of Service",
            "Privacy Policy",
            "Permissions and Data Collection Disclosure",
            "Software Warranty Disclaimer",
            "Limitation of Liability",
            "Acceptable Use Policy",
            "Copyright and Intellectual Property Policy",
            "Third-Party Software Notices",
            "Open-Source Licenses and Attributions",
            "Security and Vulnerability Disclosure Policy",
            "Software Update Policy",
            "Data Retention and Deletion Policy",
            "User Support and Complaints Policy"
    };

    private static final Map<String, String> DOCS = new LinkedHashMap<>();
    static {
        String identity = "RAY OS Desktop is developed by Sneezer Ray.\n\nFor privacy, legal, support and other product enquiries, contact:\n\nsneezerray@gmail.com\n\nNo public physical mailing address is provided.\n\n";
        DOCS.put(DOC_NAMES[0], identity +
                "RAY OS Desktop is licensed, not sold, by Sneezer Ray. You receive a limited, non-exclusive, revocable license to use this software on compatible Android TV devices for personal, lawful use. " +
                "You may not reverse engineer except where permitted by applicable law, redistribute as your own product, remove attribution, or use the software for unlawful purposes. " +
                "Third-party Android system components and APIs remain subject to their own licenses.");
        DOCS.put(DOC_NAMES[1], identity +
                "By using RAY OS Desktop, you agree to use it lawfully and responsibly. You are responsible for apps you install, files you manage, permissions you grant, and content you access. " +
                "Features depend on Android TV device capabilities, OEM firmware, and granted permissions. Sneezer Ray may provide updates or change features; Android/device manufacturer behavior may limit functionality. " +
                "Unauthorized redistribution, piracy, or misrepresentation of RAY OS Desktop is prohibited.");
        DOCS.put(DOC_NAMES[2], identity +
                "Privacy Policy (code-audit baseline): RAY OS Desktop is designed to operate primarily on-device. The current audited baseline does not include built-in advertising SDKs, analytics SDKs, or remote personal-data collection by default. " +
                "The app may process on-device: device/display information (for System/Display), network/Wi-Fi/Bluetooth state (for status/settings handoff), installed app metadata (for app launcher/shortcuts), user-selected files/media (for File Explorer), and notifications only if you grant Notification Listener access. " +
                "Legal acceptance and UI preferences are stored locally in app preferences. No microphone, camera, contacts, SMS, or precise location is requested by default. " +
                "If future versions add external services, they will be disclosed before use. You can withdraw permissions in Android settings and clear local app data.");
        DOCS.put(DOC_NAMES[3], identity +
                "Permissions and Data Collection Disclosure: RECEIVE_BOOT_COMPLETED (optional startup behavior), ACCESS_NETWORK_STATE/ACCESS_WIFI_STATE (network status), QUERY_ALL_PACKAGES/package visibility queries (installed app discovery), storage/media permissions or SAF grants (File Explorer), REQUEST_INSTALL_PACKAGES handoff (APK install), POST_NOTIFICATIONS (where supported), BIND_NOTIFICATION_LISTENER_SERVICE (only if user enables notification access), Bluetooth permissions (status/control handoff where supported). " +
                "Optional permissions can be denied; related features will be limited with clear status.");
        DOCS.put(DOC_NAMES[4], identity + "RAY OS Desktop is provided \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind, express or implied, including merchantability, fitness for a particular purpose, non-infringement, availability, or error-free operation, to the maximum extent permitted by applicable law.");
        DOCS.put(DOC_NAMES[5], identity + "To the maximum extent permitted by applicable law, Sneezer Ray shall not be liable for indirect, incidental, special, consequential, punitive damages, or loss of data, profits, or device functionality arising from use or inability to use RAY OS Desktop. Back up important data before file operations.");
        DOCS.put(DOC_NAMES[6], identity + "Acceptable Use: do not use RAY OS Desktop to violate laws, infringe intellectual property, distribute malware, bypass device security, access data without authorization, or interfere with third-party services. Only manage files/apps you have rights to use.");
        DOCS.put(DOC_NAMES[7], identity + "RAY OS Desktop branding, UI design, and original code are owned by Sneezer Ray unless otherwise stated. Android and other third-party names are trademarks of their respective owners. RAY OS is an independent product and is not affiliated with or endorsed by Microsoft. Third-party app icons and names remain property of their owners.");
        DOCS.put(DOC_NAMES[8], identity + "Third-Party Software Notices: RAY OS Desktop uses Android platform APIs/system services and may invoke device OEM components, package installer, settings screens, and storage providers. Third-party apps launched from RAY OS are governed by their own terms/privacy policies.");
        DOCS.put(DOC_NAMES[9], identity + "Open-Source Licenses and Attributions: Current audited baseline includes no additional bundled third-party open-source libraries beyond Android SDK/platform/runtime components. If open-source dependencies are added, their names, versions, licenses, and source URLs will be listed in OPEN_SOURCE_NOTICES.md and in-app.");
        DOCS.put(DOC_NAMES[10], identity + "Security and Vulnerability Disclosure: report security issues responsibly to sneezerray@gmail.com with device model, Android version, app version, reproduction steps, and impact. Do not publicly disclose vulnerabilities before a reasonable remediation window. No bug bounty is offered unless explicitly stated.");
        DOCS.put(DOC_NAMES[11], identity + "Software Update Policy: updates may be provided as APK releases. Review update details before installing. Updates may change features, permissions, or legal terms; material changes should be reviewed before acceptance. Compatibility depends on Android TV/OEM restrictions.");
        DOCS.put(DOC_NAMES[12], identity + "Data Retention and Deletion: local preferences (setup completion, legal acceptance version/timestamp, UI settings) are stored on-device. Clear RAY OS Desktop app data in Android settings to remove local data. No remote personal data store is operated by default.");
        DOCS.put(DOC_NAMES[13], identity + "User Support and Complaints: contact sneezerray@gmail.com for support, privacy, legal, or product enquiries. Include sufficient detail to identify the issue. Response times are not guaranteed. Kenya Data Protection Act, 2019 and applicable consumer protection requirements were used as a review baseline; obtain qualified legal review before relying on these documents.");
    }

    private LegalDocs() {}
    public static String get(String name) { String v = DOCS.get(name); return v == null ? "Document unavailable." : v; }
}
