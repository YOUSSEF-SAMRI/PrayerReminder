package com.tawkit.a.model;

public enum Prayer {

    FAJR, SHURUQ, DHUHR, ASR, MAGHRIB, ISHA, JUMUA;

    public boolean hasAdhan(){
        return this != SHURUQ;
    }

    public static Prayer[] dailyPrayers(){
        return new Prayer[] {FAJR, SHURUQ, DHUHR, ASR, MAGHRIB, ISHA};
    }

    public String KeyTraduction(){
        return "prayer."+ name();
    }

}
