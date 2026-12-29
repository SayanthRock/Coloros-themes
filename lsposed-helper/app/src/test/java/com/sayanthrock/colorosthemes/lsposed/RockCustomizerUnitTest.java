package com.sayanthrock.colorosthemes.lsposed;

import org.json.JSONException;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RockCustomizerUnitTest {

    @Test
    public void contrastUtilsPicksReadableInk() {
        assertEquals(0xFF111318, ContrastUtils.onColor(0xFFFFFFFF));
        assertEquals(0xFF111318, ContrastUtils.onColor(0xFFE2B884));
        assertEquals(0xFF111318, ContrastUtils.onColor(0xFF62E3A4));
        assertEquals(0xFFF7F5F0, ContrastUtils.onColor(0xFF0E1014));
        assertEquals(0xFFF7F5F0, ContrastUtils.onColor(0xFF000000));
        assertEquals("#E2B884", ContrastUtils.toHexRgb(0xFFE2B884));
    }

    @Test
    public void safetyGuardBlocksPartitionWritesAndAllowsSafeCommands() {
        assertNotNull(SafetyGuard.dangerousCommandReason("mount -o rw,remount /system"));
        assertNotNull(SafetyGuard.dangerousCommandReason("rm -rf /system/priv-app"));
        assertNotNull(SafetyGuard.dangerousCommandReason("dd if=/dev/zero of=/dev/block/boot"));
        assertNotNull(SafetyGuard.dangerousCommandReason("echo hi > /vendor/etc/foo"));
        assertNull(SafetyGuard.dangerousCommandReason("wm density 420"));
        assertNull(SafetyGuard.dangerousCommandReason("cmd overlay list"));
        assertNull(SafetyGuard.dangerousCommandReason("settings put global window_animation_scale 0.5"));
        assertNull(SafetyGuard.dangerousCommandReason("id"));
    }

    @Test
    public void safetyGuardRejectsZipSlip() {
        assertFalse(SafetyGuard.isSafeZipEntry("../evil.sh"));
        assertFalse(SafetyGuard.isSafeZipEntry("dir/../../etc/passwd"));
        assertFalse(SafetyGuard.isSafeZipEntry("/system/bin/sh"));
        assertFalse(SafetyGuard.isSafeZipEntry("foo\\..\\bar"));
        assertTrue(SafetyGuard.isSafeZipEntry("system_ext/media/themeInner/colors.xml"));
        assertTrue(SafetyGuard.isSafeZipEntry("themeInfo.xml"));
    }

    @Test
    public void iconBlacklistPreservesUnknownTokensAndTogglesIndividually() {
        String initial = "custom_oem_icon,alarm_clock,nfc";
        assertTrue(IconBlacklistHelper.isHidden(initial, "alarm_clock"));
        assertFalse(IconBlacklistHelper.isHidden(initial, "bluetooth"));

        String added = IconBlacklistHelper.setHidden(initial, "bluetooth", true);
        Set<String> set = IconBlacklistHelper.parse(added);
        assertTrue(set.contains("custom_oem_icon"));
        assertTrue(set.contains("alarm_clock"));
        assertTrue(set.contains("nfc"));
        assertTrue(set.contains("bluetooth"));

        String removed = IconBlacklistHelper.setHidden(added, "alarm_clock", false);
        assertFalse(IconBlacklistHelper.isHidden(removed, "alarm_clock"));
        assertTrue(IconBlacklistHelper.isHidden(removed, "custom_oem_icon"));
        assertTrue(IconBlacklistHelper.isHidden(removed, "bluetooth"));
    }

    @Test
    public void themeTargetRegistryAllowsOnlyVerifiedIds() {
        assertTrue(ThemeTargetRegistry.isAllowed("theme_store_overlay"));
        assertTrue(ThemeTargetRegistry.isAllowed("theme_store_colors"));
        assertTrue(ThemeTargetRegistry.isAllowed("theme_store_assets"));
        assertFalse(ThemeTargetRegistry.isAllowed("/system/app"));
        assertFalse(ThemeTargetRegistry.isAllowed("../system"));
        assertFalse(ThemeTargetRegistry.isAllowed(null));
    }

    @Test
    public void themeModuleBuilderCreatesCompleteSystemlessZip() throws Exception {
        ThemeModuleBuilder.ModuleConfig cfg = new ThemeModuleBuilder.ModuleConfig(
                "My Rock <Tweaks>", "120", "fast", "balanced", "#62e3a4", "theme_store_colors", true);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ThemeModuleBuilder.writeZip(bos, cfg);

        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                assertTrue(SafetyGuard.isSafeZipEntry(e.getName()));
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                byte[] buf = new byte[1024];
                int n;
                while ((n = zis.read(buf)) > 0) data.write(buf, 0, n);
                entries.put(e.getName(), new String(data.toByteArray(), StandardCharsets.UTF_8));
                zis.closeEntry();
            }
        }

        assertTrue(entries.containsKey("module.prop"));
        assertTrue(entries.containsKey("customize.sh"));
        assertTrue(entries.containsKey("post-fs-data.sh"));
        assertTrue(entries.containsKey("service.sh"));
        assertTrue(entries.containsKey("rootd.sh"));
        assertTrue(entries.containsKey("uninstall.sh"));
        assertTrue(entries.containsKey("config/settings.conf"));
        assertTrue(entries.containsKey("system_ext/media/themeInner/colors.xml"));
        assertTrue(entries.get("module.prop").contains("version=v3.0.0"));
        assertTrue(entries.get("config/settings.conf").contains("ROOTD_SYSTEMLESS_ONLY=true"));
        assertTrue(entries.get("config/settings.conf").contains("REFRESH_RATE=120"));
        assertTrue(entries.get("config/settings.conf").contains("ANIMATION_SCALE=fast"));
        assertTrue(entries.get("config/settings.conf").contains("DISABLE_WINDOW_BLURS=true"));
        assertTrue(entries.get("system_ext/media/themeInner/colors.xml").contains("#62E3A4"));
    }

    @Test
    public void backupCodecRoundTripsAndClampsBounds() throws Exception {
        BackupCodec.Snapshot s = new BackupCodec.Snapshot();
        s.accent = 3;
        s.uiMode = "amoled";
        s.gradient = 5;
        s.easyMode = true;
        s.language = "ml";
        s.themeTargetId = "theme_store_assets";
        s.fontScale = 1.15f;
        s.timeFormat = "24";
        s.batteryPercent = false;
        s.screenTimeoutMs = 120000;
        s.refreshRate = 120f;
        s.animationScale = "0.5";
        s.disableBlurs = true;
        s.iconBlacklist = "nfc,cast";

        String json = BackupCodec.encode(s).toString();
        BackupCodec.Snapshot decoded = BackupCodec.decode(json);
        assertEquals(3, decoded.accent);
        assertEquals("amoled", decoded.uiMode);
        assertEquals(5, decoded.gradient);
        assertTrue(decoded.easyMode);
        assertEquals("ml", decoded.language);
        assertEquals("theme_store_assets", decoded.themeTargetId);
        assertEquals(1.15f, decoded.fontScale, 0.01f);
        assertEquals("24", decoded.timeFormat);
        assertFalse(decoded.batteryPercent);
        assertEquals(120000, decoded.screenTimeoutMs);
        assertEquals(120f, decoded.refreshRate, 0.1f);
        assertEquals("0.5", decoded.animationScale);
        assertTrue(decoded.disableBlurs);
        assertEquals("nfc,cast", decoded.iconBlacklist);

        // Bounds clamping on malicious/corrupt values
        String weird = "{\"app\":\"rock-customizer\",\"accent\":99,\"font_scale\":50.0,"
                + "\"brightness\":999,\"screen_timeout_ms\":1,\"theme_target\":\"/system\","
                + "\"ui_mode\":\"bogus\",\"animation_scale\":\"evil;rm -rf /\"}";
        BackupCodec.Snapshot clamped = BackupCodec.decode(weird);
        assertEquals(7, clamped.accent);
        assertEquals(1.50f, clamped.fontScale, 0.01f);
        assertEquals(255, clamped.brightness);
        assertEquals(15000, clamped.screenTimeoutMs);
        assertEquals(ThemeTargetRegistry.DEFAULT_TARGET_ID, clamped.themeTargetId);
        assertEquals("dark", clamped.uiMode);
        assertEquals("", clamped.animationScale);
    }

    @Test(expected = JSONException.class)
    public void backupCodecRejectsForeignJson() throws Exception {
        BackupCodec.decode("{\"app\":\"other-app\"}");
    }
}
