package com.example.player

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.view.Display
import androidx.media3.common.MimeTypes

data class CodecCapability(
    val name: String,
    val mimeType: String,
    val hardwareDecoder: String?,
    val softwareDecoder: String?,
    val supports4k: Boolean,
    val supports10Bit: Boolean,
    val detailNote: String
) {
    val isSupported: Boolean get() = hardwareDecoder != null || softwareDecoder != null
}

data class AudioCapability(
    val name: String,
    val decoderAvailable: Boolean,
    val hardwarePassthroughAvailable: Boolean,
    val note: String
)

data class DisplayHdrInfo(
    val refreshRateHz: Float,
    val supportsHdr10: Boolean,
    val supportsHdr10Plus: Boolean,
    val supportsDolbyVision: Boolean,
    val supportsHlg: Boolean,
    val maxLuminanceNits: Float?
)

data class DeviceMediaCapabilities(
    val deviceModel: String,
    val androidVersion: String,
    val displayHdr: DisplayHdrInfo,
    val videoCodecs: List<CodecCapability>,
    val audioCodecs: List<AudioCapability>,
    val dolbyVisionProfiles: List<String>
)

class DeviceCapabilitiesInspector(private val context: Context) {

    fun inspect(): DeviceMediaCapabilities {
        val allCodecs = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.filter { !it.isEncoder }
        }.getOrDefault(emptyList())

        val videoSpecs = listOf(
            "H.264 / AVC" to MimeTypes.VIDEO_H264,
            "H.265 / HEVC" to MimeTypes.VIDEO_H265,
            "VP9" to MimeTypes.VIDEO_VP9,
            "AV1" to MimeTypes.VIDEO_AV1,
            "Dolby Vision" to MimeTypes.VIDEO_DOLBY_VISION
        )

        val videoCapabilities = videoSpecs.map { (label, mime) ->
            inspectVideoCodec(label, mime, allCodecs)
        }

        val dvProfiles = inspectDolbyVisionProfiles(allCodecs)
        val displayHdr = inspectDisplayHdr()
        val audioCapabilities = inspectAudioCodecs(allCodecs)

        return DeviceMediaCapabilities(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            displayHdr = displayHdr,
            videoCodecs = videoCapabilities,
            audioCodecs = audioCapabilities,
            dolbyVisionProfiles = dvProfiles
        )
    }

    private fun inspectVideoCodec(
        label: String,
        mime: String,
        codecs: List<MediaCodecInfo>
    ): CodecCapability {
        val matching = codecs.filter { info ->
            info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
        }
        val hw = matching.firstOrNull { isHardwareAccelerated(it) }
        val sw = matching.firstOrNull { !isHardwareAccelerated(it) }
        val primary = hw ?: sw

        var supports4k = false
        var supports10Bit = false
        if (primary != null) {
            runCatching {
                val caps = primary.getCapabilitiesForType(mime)
                val vCaps = caps.videoCapabilities
                if (vCaps != null) {
                    supports4k = vCaps.isSizeSupported(3840, 2160)
                }
                supports10Bit = caps.profileLevels.any { pl ->
                    when (mime) {
                        MimeTypes.VIDEO_H265 -> pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus
                        MimeTypes.VIDEO_AV1 -> pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus
                        MimeTypes.VIDEO_VP9 -> pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR
                        MimeTypes.VIDEO_DOLBY_VISION -> true
                        else -> false
                    }
                }
            }
        }

        val detailNote = when {
            hw != null -> "硬解优先 (${hw.name})"
            sw != null -> "仅软解 (${sw.name})，4K高码率可能受限"
            else -> "系统未注册此解码器，建议开启 Emby 服务端转码"
        }

        return CodecCapability(
            name = label,
            mimeType = mime,
            hardwareDecoder = hw?.name,
            softwareDecoder = sw?.name,
            supports4k = supports4k,
            supports10Bit = supports10Bit,
            detailNote = detailNote
        )
    }

    private fun inspectDolbyVisionProfiles(codecs: List<MediaCodecInfo>): List<String> {
        val dvCodecs = codecs.filter { info ->
            info.supportedTypes.any { it.equals(MimeTypes.VIDEO_DOLBY_VISION, ignoreCase = true) }
        }
        val profiles = linkedSetOf<String>()
        dvCodecs.forEach { codec ->
            runCatching {
                val caps = codec.getCapabilitiesForType(MimeTypes.VIDEO_DOLBY_VISION)
                caps.profileLevels.forEach { pl ->
                    when (pl.profile) {
                        MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvheSt -> profiles.add("Profile 8 (HEVC ST)")
                        MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvheStn -> profiles.add("Profile 5 (HEVC STN)")
                        MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvheDtr -> profiles.add("Profile 4 (HEVC DTR)")
                        MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvheDtb -> profiles.add("Profile 7 (UHD Blu-ray)")
                        MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvavSe -> profiles.add("Profile 9 (AVC)")
                        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                            pl.profile == MediaCodecInfo.CodecProfileLevel.DolbyVisionProfileDvav110
                        ) {
                            profiles.add("Profile 10 (AV1)")
                        }
                    }
                }
            }
        }
        return profiles.toList()
    }

    @Suppress("DEPRECATION")
    private fun inspectDisplayHdr(): DisplayHdrInfo {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshRate = display?.refreshRate ?: 60f
        val hdrCaps = display?.hdrCapabilities
        val types = hdrCaps?.supportedHdrTypes?.toSet() ?: emptySet()
        return DisplayHdrInfo(
            refreshRateHz = refreshRate,
            supportsHdr10 = Display.HdrCapabilities.HDR_TYPE_HDR10 in types,
            supportsHdr10Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS in types,
            supportsDolbyVision = Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION in types,
            supportsHlg = Display.HdrCapabilities.HDR_TYPE_HLG in types,
            maxLuminanceNits = hdrCaps?.desiredMaxLuminance?.takeIf { it > 0f }
        )
    }

    private fun inspectAudioCodecs(codecs: List<MediaCodecInfo>): List<AudioCapability> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outputEncodings = buildSet {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { dev ->
                dev.encodings.forEach { add(it) }
            }
        }

        fun hasDecoder(mime: String): Boolean = codecs.any { info ->
            info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
        }

        val ac3Dec = hasDecoder(MimeTypes.AUDIO_AC3)
        val eac3Dec = hasDecoder(MimeTypes.AUDIO_E_AC3)
        val trueHdDec = hasDecoder(MimeTypes.AUDIO_TRUEHD)
        val dtsDec = hasDecoder(MimeTypes.AUDIO_DTS)

        val ac3Pass = AudioFormat.ENCODING_AC3 in outputEncodings
        val eac3Pass = AudioFormat.ENCODING_E_AC3 in outputEncodings ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && AudioFormat.ENCODING_E_AC3_JOC in outputEncodings)
        val trueHdPass = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            AudioFormat.ENCODING_DOLBY_TRUEHD in outputEncodings
        val dtsPass = AudioFormat.ENCODING_DTS in outputEncodings ||
            AudioFormat.ENCODING_DTS_HD in outputEncodings

        return listOf(
            AudioCapability(
                name = "AAC",
                decoderAvailable = hasDecoder(MimeTypes.AUDIO_AAC),
                hardwarePassthroughAvailable = false,
                note = "原生系统硬/软解，全设备兼容"
            ),
            AudioCapability(
                name = "Dolby Digital (AC3)",
                decoderAvailable = ac3Dec,
                hardwarePassthroughAvailable = ac3Pass,
                note = when {
                    ac3Pass -> "当前输出设备支持直通"
                    ac3Dec -> "支持本机系统解码"
                    else -> "本机无内置 AC3 解码器，需直通外设或服务端转码"
                }
            ),
            AudioCapability(
                name = "Dolby Digital Plus (E-AC3 / Atmos)",
                decoderAvailable = eac3Dec,
                hardwarePassthroughAvailable = eac3Pass,
                note = when {
                    eac3Pass -> "当前输出链路支持 E-AC3 / Atmos 直通"
                    eac3Dec -> "支持本机系统解码输出"
                    else -> "无内置 E-AC3 解码器，建议开启服务端音轨转码"
                }
            ),
            AudioCapability(
                name = "Dolby TrueHD",
                decoderAvailable = trueHdDec,
                hardwarePassthroughAvailable = trueHdPass,
                note = when {
                    trueHdPass -> "支持 HDMI/eARC 音频直通"
                    trueHdDec -> "系统报告可用解码器"
                    else -> "手机端通常无 TrueHD 授权解码器，需连接功放直通或转码"
                }
            ),
            AudioCapability(
                name = "DTS / DTS-HD",
                decoderAvailable = dtsDec,
                hardwarePassthroughAvailable = dtsPass,
                note = when {
                    dtsPass -> "当前输出链路支持 DTS 直通"
                    dtsDec -> "系统报告可用 DTS 解码器"
                    else -> "无本机 DTS 授权解码器，建议切换音轨或开启 Emby 转码"
                }
            )
        )
    }

    private fun isHardwareAccelerated(info: MediaCodecInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            info.isHardwareAccelerated
        } else {
            val lower = info.name.lowercase()
            !lower.startsWith("omx.google.") && !lower.startsWith("c2.android.") && !lower.contains("sw")
        }
    }
}
