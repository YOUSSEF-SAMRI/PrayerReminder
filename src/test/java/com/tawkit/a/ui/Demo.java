package com.tawkit.a.ui;

import com.tawkit.a.model.*;
import java.time.*;
import java.util.*;
import javax.swing.*;

public class Demo {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
            m.put(Prayer.FAJR, LocalTime.of(5, 30));
            m.put(Prayer.SHURUQ, LocalTime.of(7, 0));
            m.put(Prayer.DHUHR, LocalTime.of(13, 0));
            m.put(Prayer.ASR, LocalTime.of(16, 0));
            m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
            m.put(Prayer.ISHA, LocalTime.of(20, 0));

            PrayerTablePanel panel = new PrayerTablePanel(k -> k.substring(k.lastIndexOf('.') + 1));
            panel.show(new DayTimes(LocalDate.now(), m));
            panel.highlight(Prayer.ASR);

            JFrame f = new JFrame("Demo A3");
            f.setContentPane(panel);
            f.setSize(1200, 200);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}