package com.sayanthrock.colorosthemes.lsposed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BrandProfileTest {

    @Test
    public void detectsPrimaryBrands() {
        assertEquals(BrandProfile.Brand.OPPO, BrandProfile.detect("OPPO", "OPPO"));
        assertEquals(BrandProfile.Brand.REALME, BrandProfile.detect("realme", "realme"));
        assertEquals(BrandProfile.Brand.ONEPLUS, BrandProfile.detect("OnePlus", "OnePlus"));
        assertTrue(BrandProfile.isPrimary(BrandProfile.Brand.REALME));
    }

    @Test
    public void detectsRedmiAndOplusFallback() {
        assertEquals(BrandProfile.Brand.REDMI_XIAOMI,
                BrandProfile.detect("Redmi", "Xiaomi"));
        assertEquals(BrandProfile.Brand.OPPO, BrandProfile.detect("", "oplus"));
        assertEquals(BrandProfile.Brand.OTHER, BrandProfile.detect("google", "Google"));
        assertFalse(BrandProfile.isPrimary(BrandProfile.Brand.REDMI_XIAOMI));
    }

    @Test
    public void skinNamesAndStores() {
        assertEquals("ColorOS", BrandProfile.skinName(BrandProfile.Brand.OPPO));
        assertEquals("realme UI", BrandProfile.skinName(BrandProfile.Brand.REALME));
        assertEquals("OxygenOS", BrandProfile.skinName(BrandProfile.Brand.ONEPLUS));
        assertTrue(BrandProfile.themeStorePackages(BrandProfile.Brand.REALME).length > 0);
        assertTrue(BrandProfile.launcherPackages(BrandProfile.Brand.ONEPLUS).length > 0);
    }

    @Test
    public void capabilitySummaryIsHonestAboutRoot() {
        assertTrue(BrandProfile.capabilitySummary(BrandProfile.Brand.REALME, false)
                .contains("need root"));
        assertTrue(BrandProfile.capabilitySummary(BrandProfile.Brand.OPPO, true)
                .contains("Root detected"));
    }
}
