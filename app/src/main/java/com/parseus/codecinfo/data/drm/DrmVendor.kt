package com.parseus.codecinfo.data.drm

import android.media.MediaDrm
import androidx.collection.*
import com.parseus.codecinfo.R
import java.util.UUID

enum class DrmVendor(
    val uuid: UUID,
    val properNameResId: Int = -1,
) {

    // List the most common vendors first so they can be found faster, especially on Android 11+.
    ClearKey(
        UUID(0x1077EFECC0B24D02L, -0x531cc3e1ad1d04b5L),
        R.string.drm_clearkey_pssh_name,
    ) {
        override fun getVendorStringProperties(): IntObjectMap<String> = CLEARKEY_STRING_PROPERTIES
    },
    DashIfClearKey(
        UUID(-2129748144642739255L, 8654423357094679310L),
        R.string.drm_clearkey_dash_if,
    ) {
        override fun getVendorStringProperties(): IntObjectMap<String> = CLEARKEY_STRING_PROPERTIES
    },
    /**
     * Not listed on DASH IF as a known DRM system; used by Netflix. Apparently a CENC version of
     * Apple's FairPlay, although identifies itself as Widevine (?). See:
     * https://developer.apple.com/forums/thread/6185
     */
    FairPlayNetflix(
        UUID(2985921618079337012L, -8332874748677350841L),
        R.string.drm_fairplay_netflix_name,
    ),
    Widevine(UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)) {
        override fun getVendorStringProperties(): IntObjectMap<String> = WIDEVINE_STRING_PROPERTIES

        override fun getVendorByteArrayProperties(): IntObjectMap<String> =
            WIDEVINE_BYTE_ARRAY_PROPERTIES
    },
    PlayReady(UUID(-0x65fb0f8667bfbd7aL, -0x546d19a41f77a06bL)) {
        override fun getVendorStringProperties(): IntObjectMap<String> = PLAYREADY_STRING_PROPERTIES
    },
    WisePlay(UUID(0x3d5e6d359b9a41e8L, -0x47bc22c3918d3bd4L)) {
        override fun getVendorStringProperties(): IntObjectMap<String> = WISEPLAY_STRING_PROPERTIES
    },

    // Those vendors are very uncommon on Android devices,
    // but they're still here for the sake of completeness.
    AdobePrimeTime(UUID(-992507800680445872L, -7199381120623628549L)),
    CiscoNDSVideoGuard(UUID(-6448827203737399526L, -7153349929997633597L)),
    CoreCrypt(UUID(-5031789394971871680L, -5933022823712443662L)),
    Irdeto(UUID(-7029884071836333870L, -9176437742005367753L)),
    Marlin(UUID(6801168765294362723L, -8541191043631480108L)),
    MobiTv(UUID(7681262094454315298L, -7309041776357940493L)),
    Nagra(UUID(-5930083867628189075L, -7670962396607644779L)),
    Verimatrix(UUID(-7338653513101981915L, -8305690818819724279L));

    open fun getVendorStringProperties(): IntObjectMap<String>? = null

    open fun getVendorByteArrayProperties(): IntObjectMap<String>? = null

    companion object {
        private val uuidMap: ScatterMap<UUID, DrmVendor> by lazy {
            mutableScatterMapOf<UUID, DrmVendor>().apply {
                entries.forEach { put(it.uuid, it) }
            }
        }

        fun getFromUuid(uuid: UUID) = uuidMap[uuid]

        /** Properties that can identify the device, the app installation or a DRM session. */
        val SENSITIVE_PROPERTIES: IntSet =
            intSetOf(
                R.string.drm_property_device_id,
                R.string.drm_property_provisioning_id,
                R.string.drm_property_service_certificate,
                R.string.drm_property_provisioning_service_certificate,
                R.string.drm_property_oem_crypto_api_session_id,
                R.string.drm_property_app_id,
                R.string.drm_property_origin,
            )

        val STANDARD_STRING_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_vendor, MediaDrm.PROPERTY_VENDOR)
                put(R.string.drm_property_version, MediaDrm.PROPERTY_VERSION)
                put(R.string.drm_property_description, MediaDrm.PROPERTY_DESCRIPTION)
                put(R.string.drm_property_algorithms, MediaDrm.PROPERTY_ALGORITHMS)
            }

        val STANDARD_BYTE_ARRAY_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_device_id, MediaDrm.PROPERTY_DEVICE_UNIQUE_ID)
            }

        val CLEARKEY_STRING_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_aidl_version, "aidlVersion")
            }

        val WIDEVINE_STRING_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_license_type, "licenseType")
                put(R.string.drm_property_security_level, "securityLevel")
                put(R.string.drm_property_system_id, "systemId")
                put(R.string.drm_property_app_id, "appId")
                put(R.string.drm_property_play_allowed, "playAllowed")
                put(R.string.drm_property_persist_allowed, "persistAllowed")
                put(R.string.drm_property_renew_allowed, "renewAllowed")
                put(R.string.drm_property_analog_output_capabilities, "analogOutputCapabilities")
                put(R.string.drm_property_can_disable_analog_output, "canDisableAnalogOutput")
                put(R.string.drm_property_renewal_server_url, "renewalServerUrl")
                put(R.string.drm_property_origin, "origin")
                put(R.string.drm_property_privacy_mode, "privacyMode")
                put(R.string.drm_property_session_sharing, "sessionSharing")
                put(R.string.drm_property_usage_reporting_support, "usageReportingSupport")
                put(R.string.drm_property_oem_crypto_api_session_id, "oemCryptoSessionId")
                put(R.string.drm_property_oem_crypto_api_version, "oemCryptoApiVersion")
                put(R.string.drm_property_hdcp_level, "hdcpLevel")
                put(R.string.drm_property_max_hdcp_level, "maxHdcpLevel")
                put(R.string.drm_property_open_sessions, "numberOfOpenSessions")
                put(R.string.drm_property_max_sessions, "maxNumberOfSessions")
                put(R.string.drm_property_current_srm_version, "CurrentSRMVersion")
                put(R.string.drm_property_srm_update_support, "SRMUpdateSupport")
                put(R.string.drm_property_resource_rating_tier, "resourceRatingTier")
            }

        val WIDEVINE_BYTE_ARRAY_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_provisioning_id, "provisioningUniqueId")
                put(R.string.drm_property_service_certificate, "serviceCertificate")
                put(
                    R.string.drm_property_provisioning_service_certificate,
                    "provisioningServiceCertificate",
                )
            }

        val PLAYREADY_STRING_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_security_level, "securityLevel")
                put(R.string.drm_property_version, "version")
                put(R.string.drm_property_device_id, "deviceUniqueId")
            }

        val WISEPLAY_STRING_PROPERTIES: IntObjectMap<String> =
            mutableIntObjectMapOf<String>().apply {
                put(R.string.drm_property_security_level, "securityLevel")
            }
    }
}
