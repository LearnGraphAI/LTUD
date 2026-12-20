package com.example.ltud.feature.profile;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ProfileDisplayHelperTest {

    @Test
    public void formatCompactAffiliation_extractsAcronymAndMajor() {
        String result = ProfileDisplayHelper.formatCompactAffiliation(
                "Học viện CNBCVT (PTIT) - CNTT",
                "CNTT • PTIT"
        );
        assertEquals("CNTT • PTIT", result);
    }

    @Test
    public void formatCompactAffiliation_withoutParentheses_usesSchoolName() {
        String result = ProfileDisplayHelper.formatCompactAffiliation(
                "ĐH Bách Khoa - Khoa học Máy tính",
                "CNTT • PTIT"
        );
        assertEquals("Khoa học Máy tính • ĐH Bách Khoa", result);
    }

    @Test
    public void formatCompactAffiliation_multipleDelimiters_splitsOnLastDelimiter() {
        String result = ProfileDisplayHelper.formatCompactAffiliation(
                "ĐH Quốc gia - TP.HCM (VNU) - CNTT",
                "CNTT • PTIT"
        );
        assertEquals("CNTT • VNU", result);
    }

    @Test
    public void formatCompactAffiliation_emptyParentheses_usesSchoolName() {
        String result = ProfileDisplayHelper.formatCompactAffiliation(
                "ĐH Công nghệ () - CNTT",
                "CNTT • PTIT"
        );
        assertEquals("CNTT • ĐH Công nghệ ()", result);
    }

    @Test
    public void formatCompactAffiliation_withoutDash_returnsTrimmedInput() {
        String result = ProfileDisplayHelper.formatCompactAffiliation(
                "  ĐH Công nghệ  ",
                "CNTT • PTIT"
        );
        assertEquals("ĐH Công nghệ", result);
    }

    @Test
    public void formatCompactAffiliation_blankOrNull_returnsFallback() {
        assertEquals("CNTT • PTIT", ProfileDisplayHelper.formatCompactAffiliation(null, "CNTT • PTIT"));
        assertEquals("CNTT • PTIT", ProfileDisplayHelper.formatCompactAffiliation("   ", "CNTT • PTIT"));
    }

    @Test
    public void combineAffiliation_handlesBothOneAndBlankValues() {
        assertEquals("PTIT - CNTT", ProfileDisplayHelper.combineAffiliation("  PTIT ", " CNTT  "));
        assertEquals("PTIT", ProfileDisplayHelper.combineAffiliation("PTIT", "   "));
        assertEquals("CNTT", ProfileDisplayHelper.combineAffiliation(null, "CNTT"));
        assertEquals("", ProfileDisplayHelper.combineAffiliation(null, "  "));
    }

    @Test
    public void splitAffiliation_splitsOnLastDelimiterAndNormalizesBlanks() {
        ProfileDisplayHelper.AffiliationParts multiDash =
                ProfileDisplayHelper.splitAffiliation("ĐH Quốc gia - TP.HCM (VNU) - CNTT");
        assertEquals(new ProfileDisplayHelper.AffiliationParts("ĐH Quốc gia - TP.HCM (VNU)", "CNTT"), multiDash);
        assertEquals(multiDash.hashCode(),
                new ProfileDisplayHelper.AffiliationParts("ĐH Quốc gia - TP.HCM (VNU)", "CNTT").hashCode());

        ProfileDisplayHelper.AffiliationParts single =
                ProfileDisplayHelper.splitAffiliation("  ĐH Bách Khoa  ");
        assertEquals(new ProfileDisplayHelper.AffiliationParts("ĐH Bách Khoa", null), single);

        ProfileDisplayHelper.AffiliationParts blank = ProfileDisplayHelper.splitAffiliation("   ");
        assertEquals(new ProfileDisplayHelper.AffiliationParts(null, null), blank);

        ProfileDisplayHelper.AffiliationParts nullInput = ProfileDisplayHelper.splitAffiliation(null);
        assertEquals(new ProfileDisplayHelper.AffiliationParts(null, null), nullInput);
    }
}
