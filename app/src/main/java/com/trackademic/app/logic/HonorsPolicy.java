package com.trackademic.app.logic;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * A school's Latin honors rules. Schools differ, so a student can edit all of it.
 * The JSON form is the same one the website saves, so both show the same rules.
 */
public class HonorsPolicy {

    /** One honors level, such as Cum laude: GWA up to maxGwa and no grade worse than maxLowest. */
    public static class Level {
        private final String id;
        private final String title;
        private final double maxGwa;
        private final double maxLowest;

        public Level(String id, String title, double maxGwa, double maxLowest) {
            this.id = id;
            this.title = title;
            this.maxGwa = maxGwa;
            this.maxLowest = maxLowest;
        }

        public boolean qualifies(double gwa, double lowestGrade) {
            return gwa <= maxGwa && lowestGrade <= maxLowest;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public double getMaxGwa() { return maxGwa; }
        public double getMaxLowest() { return maxLowest; }
    }

    /** A requirement the app cannot check, so the student confirms it by hand (residency, load...). */
    public static class Extra {
        private final String id;
        private final String label;
        private final String detail;

        public Extra(String id, String label, String detail) {
            this.id = id;
            this.label = label;
            this.detail = detail;
        }

        public String getId() { return id; }
        public String getLabel() { return label; }
        public String getDetail() { return detail; }
    }

    private final double failAt;
    private final boolean noFailing;
    private final boolean noIncomplete;
    private final boolean noDropped;
    private final List<Level> levels; // best level first (smallest GWA limit)
    private final List<Extra> extras;

    public HonorsPolicy(double failAt, boolean noFailing, boolean noIncomplete, boolean noDropped,
                        List<Level> levels, List<Extra> extras) {
        this.failAt = failAt;
        this.noFailing = noFailing;
        this.noIncomplete = noIncomplete;
        this.noDropped = noDropped;
        List<Level> sorted = new ArrayList<>(levels);
        Collections.sort(sorted, (a, b) -> Double.compare(a.maxGwa, b.maxGwa));
        this.levels = Collections.unmodifiableList(sorted);
        this.extras = Collections.unmodifiableList(new ArrayList<>(extras));
    }

    /** The rules most Philippine universities use. */
    public static HonorsPolicy defaults() {
        List<Level> levels = new ArrayList<>();
        levels.add(new Level("SUMMA", "Summa cum laude", 1.25, 1.75));
        levels.add(new Level("MAGNA", "Magna cum laude", 1.50, 2.00));
        levels.add(new Level("CUM", "Cum laude", 1.75, 2.50));
        List<Extra> extras = new ArrayList<>();
        extras.add(new Extra("residency", "Residency",
                "Finished the required years or units in your school. Rules differ by school, so confirm yours."));
        extras.add(new Extra("load", "Regular load",
                "Carried the regular load each term, as your school defines it."));
        return new HonorsPolicy(5.0, true, true, true, levels, extras);
    }

    public double getFailAt() { return failAt; }
    public boolean isNoFailing() { return noFailing; }
    public boolean isNoIncomplete() { return noIncomplete; }
    public boolean isNoDropped() { return noDropped; }
    public List<Level> getLevels() { return levels; }
    public List<Extra> getExtras() { return extras; }

    /** True when these are exactly the default rules. */
    public boolean isDefault() {
        return toJson().equals(defaults().toJson());
    }

    public String toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("failAt", failAt);
            o.put("noFailing", noFailing);
            o.put("noInc", noIncomplete);
            o.put("noDropped", noDropped);
            JSONArray tiers = new JSONArray();
            for (Level l : levels) {
                JSONObject t = new JSONObject();
                t.put("id", l.id);
                t.put("title", l.title);
                t.put("maxGwa", l.maxGwa);
                t.put("maxLow", l.maxLowest);
                tiers.put(t);
            }
            o.put("tiers", tiers);
            JSONArray ex = new JSONArray();
            for (Extra x : extras) {
                JSONObject e = new JSONObject();
                e.put("id", x.id);
                e.put("label", x.label);
                e.put("detail", x.detail);
                ex.put(e);
            }
            o.put("extras", ex);
            return o.toString();
        } catch (JSONException e) {
            return "";
        }
    }

    /** Reads saved rules. Missing or damaged data gives the default rules. */
    public static HonorsPolicy fromJson(String json) {
        if (json == null || json.trim().isEmpty()) return defaults();
        try {
            JSONObject o = new JSONObject(json);
            JSONArray t = o.optJSONArray("tiers");
            if (t == null || t.length() == 0) return defaults();
            List<Level> levels = new ArrayList<>();
            for (int i = 0; i < t.length(); i++) {
                JSONObject x = t.getJSONObject(i);
                String title = x.optString("title", "Honors");
                levels.add(new Level(x.optString("id", "t" + i), title.isEmpty() ? "Honors" : title,
                        x.optDouble("maxGwa", 1.75), x.optDouble("maxLow", 5.0)));
            }
            List<Extra> extras = new ArrayList<>();
            JSONArray ex = o.optJSONArray("extras");
            if (ex != null) {
                for (int i = 0; i < ex.length(); i++) {
                    JSONObject x = ex.getJSONObject(i);
                    String label = x.optString("label", "Requirement");
                    extras.add(new Extra(x.optString("id", "x" + i), label.isEmpty() ? "Requirement" : label,
                            x.optString("detail", "")));
                }
            }
            return new HonorsPolicy(o.optDouble("failAt", 5.0), o.optBoolean("noFailing", true),
                    o.optBoolean("noInc", true), o.optBoolean("noDropped", true), levels, extras);
        } catch (JSONException e) {
            return defaults();
        }
    }

    /** Reads a number the student typed. A comma works as a decimal point. Returns null if it is not a number. */
    public static Double parseNumber(CharSequence text) {
        if (text == null) return null;
        String s = text.toString().trim().replace(',', '.');
        if (s.isEmpty()) return null;
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
            return Math.round(v * 1000.0) / 1000.0;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String format(double v) {
        return String.format(Locale.US, "%.2f", v);
    }
}