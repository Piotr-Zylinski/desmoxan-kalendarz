package pl.desmoxan.kalendarz;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Plan kuracji: 25 dni, liczba tabletek na dzien wg kalendarza Desmoxan,
 * domyslne godziny (szablony) dla kazdej liczby tabletek oraz stan kazdej dawki.
 * Wszystko zapisywane w SharedPreferences.
 */
public final class Plan {

    public static final int DAYS = 25;
    /** Liczba tabletek w kolejnych dniach (dzien 1 = indeks 0). */
    public static final int[] COUNTS = {
            6, 6, 6,
            5, 5, 5, 5, 5, 5, 5, 5, 5,
            4, 4, 4, 4,
            3, 3, 3, 3,
            2, 2, 2, 2,
            1
    };

    public static final int PLANNED = 0;
    public static final int TAKEN = 1;
    public static final int MOVED = 2;

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter DATE_SHORT = DateTimeFormatter.ofPattern("dd.MM");
    private static final String[] WEEKDAYS = {"pn", "wt", "śr", "cz", "pt", "so", "nd"};

    private static final String PREFS = "plan";

    public static class Dose {
        public int id;
        public int m;          // minuty od polnocy danego dnia (moze byc >= 1440 = po polnocy)
        public int s;          // PLANNED / TAKEN / MOVED
        public boolean extra;  // dodana przez "pomin i dodaj na koniec dnia"
        public int from = -1;  // id dawki, z ktorej przesunieto
    }

    public static class Day {
        public int index;
        public int nextId;
        public final List<Dose> doses = new ArrayList<>();

        public Dose byId(int id) {
            for (Dose d : doses) if (d.id == id) return d;
            return null;
        }

        public List<Dose> sorted() {
            List<Dose> l = new ArrayList<>(doses);
            Collections.sort(l, (a, b) -> Integer.compare(a.m, b.m));
            return l;
        }

        public int takenCount() {
            int n = 0;
            for (Dose d : doses) if (d.s == TAKEN) n++;
            return n;
        }
    }

    public static class Next {
        public int day;
        public int id;
        public long at;
    }

    private final SharedPreferences p;

    public Plan(Context c) {
        p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------- data startu ----------

    public LocalDate getStart() {
        String s = p.getString("start", null);
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** Ustawia nowa date startu i czysci postep (odhaczone dawki). */
    public void startNew(LocalDate d) {
        clearProgress();
        p.edit().putString("start", d.toString()).commit();
    }

    public void clearProgress() {
        SharedPreferences.Editor e = p.edit();
        e.remove("start");
        for (int i = 0; i < DAYS; i++) e.remove("day_" + i);
        e.commit();
    }

    public int todayIndex() {
        LocalDate s = getStart();
        if (s == null) return Integer.MIN_VALUE;
        return (int) ChronoUnit.DAYS.between(s, LocalDate.now());
    }

    public LocalDate dateOf(int day) {
        return getStart().plusDays(day);
    }

    // ---------- ustawienia ----------

    public int getShiftMinutes() {
        return p.getInt("shift", 180);
    }

    public void setShiftMinutes(int m) {
        p.edit().putInt("shift", m).commit();
    }

    // ---------- szablony godzin ----------

    public static int[] defaultTemplate(int n) {
        switch (n) {
            case 6: return new int[]{8 * 60, 11 * 60, 14 * 60, 17 * 60, 20 * 60, 23 * 60};
            case 5: return new int[]{8 * 60, 11 * 60, 14 * 60, 17 * 60, 20 * 60};
            case 4: return new int[]{8 * 60, 12 * 60, 16 * 60, 20 * 60};
            case 3: return new int[]{10 * 60, 15 * 60, 20 * 60};
            case 2: return new int[]{10 * 60, 20 * 60};
            default: return new int[]{15 * 60};
        }
    }

    public int[] getTemplate(int n) {
        String s = p.getString("tpl_" + n, null);
        if (s == null) return defaultTemplate(n);
        String[] parts = s.split(",");
        if (parts.length != n) return defaultTemplate(n);
        int[] r = new int[n];
        try {
            for (int i = 0; i < n; i++) r[i] = Integer.parseInt(parts[i].trim());
        } catch (NumberFormatException e) {
            return defaultTemplate(n);
        }
        return r;
    }

    private void setTemplate(int n, int[] t) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(t[i]);
        }
        p.edit().putString("tpl_" + n, sb.toString()).commit();
    }

    /**
     * Zmienia godzine tabletki nr origId (0..n-1) dla WSZYSTKICH dni z n tabletkami:
     * zmienia szablon i aktualizuje dni dzisiejsze/przyszle, w ktorych ta dawka nie jest jeszcze odhaczona.
     */
    public void applyTimeToAll(int n, int origId, int m) {
        int[] t = getTemplate(n);
        if (origId < 0 || origId >= t.length) return;
        t[origId] = m;
        setTemplate(n, t);
        int today = todayIndex();
        for (int d = 0; d < DAYS; d++) {
            if (COUNTS[d] != n || d < today || !hasStored(d)) continue;
            Day day = getDay(d);
            Dose x = day.byId(origId);
            if (x != null && x.s == PLANNED && !x.extra) {
                x.m = m;
                saveDay(day);
            }
        }
    }

    /** Przywraca godziny jak w papierowym kalendarzu dla wszystkich dni. */
    public void resetTemplates() {
        for (int n = 1; n <= 6; n++) {
            int[] t = defaultTemplate(n);
            for (int i = 0; i < t.length; i++) applyTimeToAll(n, i, t[i]);
            p.edit().remove("tpl_" + n).commit();
        }
    }

    // ---------- dni ----------

    public boolean hasStored(int d) {
        return p.contains("day_" + d);
    }

    public Day getDay(int d) {
        String s = p.getString("day_" + d, null);
        if (s != null) {
            try {
                JSONObject o = new JSONObject(s);
                Day day = new Day();
                day.index = d;
                day.nextId = o.getInt("next");
                JSONArray a = o.getJSONArray("doses");
                for (int i = 0; i < a.length(); i++) {
                    JSONObject j = a.getJSONObject(i);
                    Dose x = new Dose();
                    x.id = j.getInt("id");
                    x.m = j.getInt("m");
                    x.s = j.getInt("s");
                    x.extra = j.optBoolean("x", false);
                    x.from = j.optInt("f", -1);
                    day.doses.add(x);
                }
                return day;
            } catch (JSONException ignored) {
                // uszkodzone dane - wracamy do szablonu
            }
        }
        Day day = new Day();
        day.index = d;
        int[] t = getTemplate(COUNTS[d]);
        for (int i = 0; i < t.length; i++) {
            Dose x = new Dose();
            x.id = i;
            x.m = t[i];
            x.s = PLANNED;
            day.doses.add(x);
        }
        day.nextId = t.length;
        return day;
    }

    public void saveDay(Day day) {
        try {
            JSONObject o = new JSONObject();
            o.put("next", day.nextId);
            JSONArray a = new JSONArray();
            for (Dose x : day.doses) {
                JSONObject j = new JSONObject();
                j.put("id", x.id);
                j.put("m", x.m);
                j.put("s", x.s);
                j.put("x", x.extra);
                j.put("f", x.from);
                a.put(j);
            }
            o.put("doses", a);
            p.edit().putString("day_" + day.index, o.toString()).commit();
        } catch (JSONException ignored) {
        }
    }

    // ---------- akcje na dawkach ----------

    public void take(int d, int id) {
        if (d < 0 || d >= DAYS) return;
        Day day = getDay(d);
        Dose x = day.byId(id);
        if (x == null || x.s != PLANNED) return;
        x.s = TAKEN;
        saveDay(day);
    }

    /** Godzina, na ktora trafi dawka po "pomin i dodaj na koniec dnia". */
    public int previewMoveTime(int d, int id) {
        Day day = getDay(d);
        Dose x = day.byId(id);
        if (x == null) return -1;
        int last = x.m;
        for (Dose o : day.doses) {
            if (o.id != x.id && o.s != MOVED && o.m > last) last = o.m;
        }
        return last + getShiftMinutes();
    }

    /** Pomija dawke i dodaje nowa na koniec dnia. Zwraca nowa godzine (minuty) albo -1. */
    public int moveToEnd(int d, int id) {
        if (d < 0 || d >= DAYS) return -1;
        int nm = previewMoveTime(d, id);
        Day day = getDay(d);
        Dose x = day.byId(id);
        if (x == null || x.s != PLANNED || nm < 0) return -1;
        x.s = MOVED;
        Dose n = new Dose();
        n.id = day.nextId++;
        n.m = nm;
        n.s = PLANNED;
        n.extra = true;
        n.from = x.id;
        day.doses.add(n);
        saveDay(day);
        return nm;
    }

    /** Cofa "wzieta" albo "przesunieta". Zwraca false, jesli sie nie da. */
    public boolean undo(int d, int id) {
        Day day = getDay(d);
        Dose x = day.byId(id);
        if (x == null) return false;
        if (x.s == TAKEN) {
            x.s = PLANNED;
        } else if (x.s == MOVED) {
            Dose child = null;
            for (Dose o : day.doses) if (o.extra && o.from == x.id) child = o;
            if (child != null && child.s != PLANNED) return false;
            if (child != null) day.doses.remove(child);
            x.s = PLANNED;
        } else {
            return false;
        }
        saveDay(day);
        return true;
    }

    public void setDoseTime(int d, int id, int m) {
        Day day = getDay(d);
        Dose x = day.byId(id);
        if (x == null) return;
        x.m = m;
        saveDay(day);
    }

    /** Przywraca godziny z szablonu dla nieodhaczonych dawek danego dnia. */
    public void resetDayTimes(int d) {
        Day day = getDay(d);
        int[] t = getTemplate(COUNTS[d]);
        for (Dose x : day.doses) {
            if (!x.extra && x.s == PLANNED && x.id < t.length) x.m = t[x.id];
        }
        saveDay(day);
    }

    // ---------- alarmy ----------

    public long triggerMillis(int d, int m) {
        LocalDateTime t = getStart().plusDays(d).atStartOfDay().plusMinutes(m);
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public boolean isOverdue(int d, Dose x) {
        return x.s == PLANNED && triggerMillis(d, x.m) < System.currentTimeMillis();
    }

    /** Najblizsza zaplanowana dawka pozniejsza niz 'after'. */
    public Next findNext(long after) {
        if (getStart() == null) return null;
        Next best = null;
        int from = Math.max(0, todayIndex() - 1);
        for (int d = from; d < DAYS; d++) {
            Day day = getDay(d);
            for (Dose x : day.doses) {
                if (x.s != PLANNED) continue;
                long at = triggerMillis(d, x.m);
                if (at > after && (best == null || at < best.at)) {
                    best = new Next();
                    best.day = d;
                    best.id = x.id;
                    best.at = at;
                }
            }
        }
        return best;
    }

    // ---------- formatowanie ----------

    public static String hm(int m) {
        int mm = ((m % 1440) + 1440) % 1440;
        String s = String.format(Locale.ROOT, "%02d:%02d", mm / 60, mm % 60);
        if (m >= 1440) s += " (po północy)";
        return s;
    }

    public static String hmShort(int m) {
        int mm = ((m % 1440) + 1440) % 1440;
        return String.format(Locale.ROOT, "%02d:%02d", mm / 60, mm % 60);
    }

    public static String duration(int m) {
        int h = m / 60;
        int r = m % 60;
        if (h == 0) return r + " min";
        if (r == 0) return h + " godz.";
        return h + " godz. " + r + " min";
    }

    public static String weekday(LocalDate d) {
        return WEEKDAYS[d.getDayOfWeek().getValue() - 1];
    }

    public static String tablets(int n) {
        if (n == 1) return "1 tabletka";
        if (n >= 2 && n <= 4) return n + " tabletki";
        return n + " tabletek";
    }

    /** Numer tabletki w danym dniu (1..n), liczony po godzinach, bez przesunietych. */
    public static int ordinal(Day day, Dose x) {
        int k = 0;
        for (Dose o : day.sorted()) {
            if (o.s == MOVED) continue;
            k++;
            if (o.id == x.id) return k;
        }
        return k;
    }
}
