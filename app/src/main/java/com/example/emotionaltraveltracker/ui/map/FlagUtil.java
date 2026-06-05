package com.example.emotionaltraveltracker.ui.map;

import java.util.Locale;

public class FlagUtil {
    public static String getFlagEmoji(String countryName) {
        if(countryName == null || countryName.trim().isEmpty()) {
            return "\uD83C\uDF0D";
        }

        String countryCode = getCountryCodeByName(countryName.trim());

        if (countryCode.isEmpty()) {
            return "\uD83C\uDF0D";
        }

        int firstLetter = Character.codePointAt(countryCode, 0) - 0x41 + 0x1F1E6;
        int secondLetter = Character.codePointAt(countryCode, 1) - 0x41 + 0x1F1E6;

        return new String(Character.toChars(firstLetter)) + new String(Character.toChars(secondLetter));
    }

    private static String getCountryCodeByName(String countryName) {
        for (String isoCode : Locale.getISOCountries()) {
            Locale locale = new Locale("", isoCode);

            if (locale.getDisplayCountry(Locale.ENGLISH).equalsIgnoreCase(countryName)) {
                return isoCode;
            }

            if (locale.getDisplayCountry().equalsIgnoreCase(countryName)) {
                return isoCode;
            }
        }
        return "";
    }
}
