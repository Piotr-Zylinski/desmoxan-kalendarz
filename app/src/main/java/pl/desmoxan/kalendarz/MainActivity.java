package pl.desmoxan.kalendarz;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class MainActivity extends Activity {

    private Plan plan;
    private LinearLayout root;
    private LocalDate pickedStart = LocalDate.now();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        plan = new Plan(this);
        Notifs.ensureChannel(this);
        ScrollView sv = new ScrollView(this);
        root = Ui.vbox(this);
        int p = Ui.dp(this, 16);
        root.setPadding(p, p, p, Ui.dp(this, 32));
        sv.addView(root);
        setContentView(sv);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        AlarmScheduler.reschedule(this);
        render();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        render();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Ustawienia").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void render() {
        root.removeAllViews();
        if (plan.getStart() == null) {
            renderSetup();
            return;
        }
        renderWarnings();

        int t = plan.todayIndex();
        LocalDate today = LocalDate.now();
        if (t < 0) {
            Ui.add(root, Ui.text(this, "Kuracja zaczyna się " + plan.getStart().format(Plan.DATE)
                    + " (za " + (-t) + " dn.)", 20, Ui.TEXT, true), 0);
        } else if (t >= Plan.DAYS) {
            Ui.add(root, Ui.text(this, "Kuracja zakończona 🎉", 24, Ui.GREEN, true), 0);
            Ui.add(root, Ui.text(this, "Wszystkie 25 dni za Tobą. Gratulacje!", 16, Ui.TEXT, false), 6);
        } else {
            Ui.add(root, Ui.text(this, "Dzień " + (t + 1) + " z " + Plan.DAYS, 26, Ui.DARK_BLUE, true), 0);
            Ui.add(root, Ui.text(this, today.format(Plan.DATE) + " (" + Plan.weekday(today) + ") · "
                    + Plan.tablets(Plan.COUNTS[t]), 16, Ui.GREY, false), 2);
            if (t < 5) {
                Ui.add(root, Ui.text(this, "Pamiętaj: najpóźniej 5. dnia kuracji całkowicie przestań palić.",
                        14, Ui.ORANGE, false), 6);
            }
            Ui.add(root, Ui.text(this, "Dotknij godziny, żeby ją zmienić.", 13, Ui.GREY, false), 8);
            DoseViews.addDoseRows(this, plan, t, root, this::render);
        }

        Plan.Next n = plan.findNext(System.currentTimeMillis());
        String next;
        if (n == null) {
            next = "Brak kolejnych alarmów.";
        } else {
            LocalDateTime at = LocalDateTime.ofInstant(Instant.ofEpochMilli(n.at), ZoneId.systemDefault());
            next = "⏰ Następny alarm: " + at.toLocalDate().format(Plan.DATE_SHORT) + " o "
                    + Plan.hmShort(at.getHour() * 60 + at.getMinute());
        }
        Ui.add(root, Ui.text(this, next, 15, Ui.TEXT, true), 16);

        Ui.add(root, Ui.text(this, "Cały plan", 20, Ui.TEXT, true), 24);
        Ui.add(root, Ui.text(this, "Dotknij dnia, żeby zobaczyć szczegóły lub zmienić godziny.",
                13, Ui.GREY, false), 2);
        for (int d = 0; d < Plan.DAYS; d++) {
            Ui.add(root, dayRow(d, t), 8);
        }
    }

    private LinearLayout dayRow(int d, int todayIdx) {
        int bg = d == todayIdx ? Ui.TODAY_BG : (d < todayIdx ? Ui.PAST_BG : Ui.WHITE);
        LinearLayout card = Ui.card(this, bg);
        LocalDate date = plan.dateOf(d);
        Plan.Day day = plan.getDay(d);
        int n = Plan.COUNTS[d];

        LinearLayout top = Ui.hbox(this);
        top.addView(Ui.text(this, "Dzień " + (d + 1), 17, Ui.DARK_BLUE, true));
        TextView dateTv = Ui.text(this, "  " + date.format(Plan.DATE_SHORT) + " (" + Plan.weekday(date) + ")",
                15, Ui.GREY, false);
        Ui.addWeighted(top, dateTv, 1f, 0);
        int taken = day.takenCount();
        TextView prog = Ui.text(this, taken == n ? "✓ " + taken + "/" + n : taken + "/" + n,
                15, taken == n ? Ui.GREEN : Ui.GREY, taken == n);
        prog.setGravity(Gravity.END);
        top.addView(prog);
        card.addView(top);

        StringBuilder sb = new StringBuilder(Plan.tablets(n)).append(":  ");
        boolean first = true;
        for (Plan.Dose x : day.sorted()) {
            if (x.s == Plan.MOVED) continue;
            if (!first) sb.append("  ");
            sb.append(Plan.hmShort(x.m));
            if (x.s == Plan.TAKEN) sb.append("✓");
            first = false;
        }
        Ui.add(card, Ui.text(this, sb.toString(), 15, Ui.TEXT, false), 4);

        card.setOnClickListener(v -> startActivity(new Intent(this, DayActivity.class).putExtra("day", d)));
        return card;
    }

    private void renderSetup() {
        Ui.add(root, Ui.text(this, "Kalendarz rzucania palenia z Desmoxanem", 24, Ui.DARK_BLUE, true), 0);
        Ui.add(root, Ui.text(this, "Kuracja trwa 25 dni: 6 tabletek dziennie (dni 1–3), 5 (dni 4–12), "
                + "4 (dni 13–16), 3 (dni 17–20), 2 (dni 21–24) i 1 tabletka w dniu 25. "
                + "Aplikacja przypomni o każdej tabletce alarmem jak budzik.", 16, Ui.TEXT, false), 12);
        Ui.add(root, Ui.text(this, "Pierwszy dzień kuracji:", 16, Ui.GREY, false), 24);
        Button date = Ui.button(this, pickedStart.format(Plan.DATE), Ui.BLUE);
        date.setOnClickListener(v -> new DatePickerDialog(this, (view, y, m, dd) -> {
            pickedStart = LocalDate.of(y, m + 1, dd);
            render();
        }, pickedStart.getYear(), pickedStart.getMonthValue() - 1, pickedStart.getDayOfMonth()).show());
        Ui.add(root, date, 6);
        Button go = Ui.button(this, "Rozpocznij", Ui.GREEN);
        go.setTextSize(18);
        go.setOnClickListener(v -> {
            plan.startNew(pickedStart);
            AlarmScheduler.reschedule(this);
            render();
        });
        Ui.add(root, go, 16);
        Ui.add(root, Ui.text(this, "Godziny tabletek możesz później zmienić – dla jednego dnia "
                + "albo dla wszystkich dni z tą samą liczbą tabletek.", 14, Ui.GREY, false), 16);
    }

    private void renderWarnings() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null && !nm.areNotificationsEnabled()) {
            warning("Powiadomienia są wyłączone – alarm nie zadzwoni.", "Włącz powiadomienia",
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
        if (Build.VERSION.SDK_INT >= 34 && nm != null && !nm.canUseFullScreenIntent()) {
            warning("Alarm nie może wyświetlić się na pełnym ekranie.", "Zezwól",
                    new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:" + getPackageName())));
        }
        AlarmManager am = getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT >= 31 && am != null && !am.canScheduleExactAlarms()) {
            warning("Brak zgody na dokładne alarmy – przypomnienia mogą się spóźniać.", "Zezwól",
                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())));
        }
    }

    private void warning(String msg, String btn, Intent intent) {
        LinearLayout card = Ui.card(this, 0xFFFFF3E0);
        card.addView(Ui.text(this, "⚠ " + msg, 15, Ui.RED, true));
        Button b = Ui.button(this, btn, Ui.ORANGE);
        b.setOnClickListener(v -> {
            try {
                startActivity(intent);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        Ui.add(card, b, 8);
        Ui.add(root, card, 0);
        Ui.add(root, new TextView(this), 4);
    }
}
