package pl.desmoxan.kalendarz;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;

public class SettingsActivity extends Activity {

    private Plan plan;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        plan = new Plan(this);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        ScrollView sv = new ScrollView(this);
        root = Ui.vbox(this);
        int p = Ui.dp(this, 16);
        root.setPadding(p, p, p, Ui.dp(this, 32));
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void section(String title) {
        Ui.add(root, Ui.text(this, title, 19, Ui.DARK_BLUE, true), 22);
    }

    private void render() {
        root.removeAllViews();

        // --- data startu ---
        section("Pierwszy dzień kuracji");
        LocalDate start = plan.getStart();
        Ui.add(root, Ui.text(this, start == null ? "nie ustawiono" : start.format(Plan.DATE),
                17, Ui.TEXT, false), 4);
        Button change = Ui.button(this, "Zmień datę startu", Ui.BLUE);
        change.setOnClickListener(v -> {
            LocalDate s = start == null ? LocalDate.now() : start;
            new DatePickerDialog(this, (view, y, m, d) -> {
                LocalDate nd = LocalDate.of(y, m + 1, d);
                new AlertDialog.Builder(this)
                        .setTitle("Nowa data startu: " + nd.format(Plan.DATE))
                        .setMessage("Odhaczone tabletki zostaną wyczyszczone. Ustawione godziny zostają.")
                        .setPositiveButton("Zmień", (di, w) -> {
                            plan.startNew(nd);
                            AlarmScheduler.reschedule(this);
                            render();
                        })
                        .setNegativeButton("Anuluj", null)
                        .show();
            }, s.getYear(), s.getMonthValue() - 1, s.getDayOfMonth()).show();
        });
        Ui.add(root, change, 6);

        // --- przesuniecie ---
        section("Pomiń i dodaj na koniec dnia");
        Ui.add(root, Ui.text(this, "Pominięta tabletka trafia tyle czasu po ostatniej tabletce dnia:",
                14, Ui.GREY, false), 4);
        LinearLayout shiftRow = Ui.hbox(this);
        Button minus = Ui.button(this, "−30 min", Ui.GREY);
        TextView val = Ui.text(this, Plan.duration(plan.getShiftMinutes()), 20, Ui.TEXT, true);
        val.setGravity(android.view.Gravity.CENTER);
        Button plus = Ui.button(this, "+30 min", Ui.GREY);
        minus.setOnClickListener(v -> {
            plan.setShiftMinutes(Math.max(30, plan.getShiftMinutes() - 30));
            render();
        });
        plus.setOnClickListener(v -> {
            plan.setShiftMinutes(Math.min(8 * 60, plan.getShiftMinutes() + 30));
            render();
        });
        Ui.addWeighted(shiftRow, minus, 1f, 0);
        Ui.addWeighted(shiftRow, val, 1.2f, 8);
        Ui.addWeighted(shiftRow, plus, 1f, 8);
        Ui.add(root, shiftRow, 6);

        // --- domyslne godziny ---
        section("Domyślne godziny");
        Ui.add(root, Ui.text(this, "Zmiana tutaj dotyczy wszystkich dni z daną liczbą tabletek "
                + "(dawki już odhaczone i dni minione zostają bez zmian).", 14, Ui.GREY, false), 4);
        for (int n = 6; n >= 1; n--) {
            final int cnt = n;
            LinearLayout card = Ui.card(this, Ui.WHITE);
            card.addView(Ui.text(this, Plan.tablets(n), 16, Ui.DARK_BLUE, true));
            int[] t = plan.getTemplate(n);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < t.length; i++) {
                if (i > 0) sb.append("   ");
                sb.append(Plan.hmShort(t[i]));
            }
            Ui.add(card, Ui.text(this, sb.toString(), 16, Ui.TEXT, false), 2);
            card.setOnClickListener(v -> editTemplate(cnt));
            Ui.add(root, card, 8);
        }
        Button resetTpl = Ui.button(this, "Przywróć godziny z kalendarza", Ui.LIGHT_GREY);
        resetTpl.setTextColor(Ui.TEXT);
        resetTpl.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Przywrócić domyślne godziny?")
                .setMessage("Godziny wrócą do tych z papierowego kalendarza (dla nieodhaczonych tabletek).")
                .setPositiveButton("Przywróć", (d, w) -> {
                    plan.resetTemplates();
                    AlarmScheduler.reschedule(this);
                    render();
                })
                .setNegativeButton("Anuluj", null)
                .show());
        Ui.add(root, resetTpl, 10);

        // --- alarm i uprawnienia ---
        section("Alarm");
        Button test = Ui.button(this, "Testuj alarm (za 10 sekund)", Ui.BLUE);
        test.setOnClickListener(v -> {
            AlarmScheduler.scheduleTest(this, 10_000L);
            Toast.makeText(this, "Alarm zadzwoni za 10 s – możesz zablokować ekran.",
                    Toast.LENGTH_LONG).show();
        });
        Ui.add(root, test, 6);

        Button notif = Ui.button(this, "Ustawienia powiadomień", Ui.GREY);
        notif.setOnClickListener(v -> open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
        Ui.add(root, notif, 6);

        if (Build.VERSION.SDK_INT >= 34) {
            Button fsi = Ui.button(this, "Alarm na pełnym ekranie", Ui.GREY);
            fsi.setOnClickListener(v -> open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName()))));
            Ui.add(root, fsi, 6);
        }

        Button battery = Ui.button(this, "Optymalizacja baterii (ustaw „bez ograniczeń”)", Ui.GREY);
        battery.setOnClickListener(v -> open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        Ui.add(root, battery, 6);

        // --- reset ---
        section("Od nowa");
        Button reset = Ui.button(this, "Zacznij kurację od nowa", Ui.RED);
        reset.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Zacząć od nowa?")
                .setMessage("Usunie datę startu i wszystkie odhaczone tabletki. Ustawione godziny zostają.")
                .setPositiveButton("Tak, od nowa", (d, w) -> {
                    plan.clearProgress();
                    AlarmScheduler.afterAction(this);
                    finish();
                })
                .setNegativeButton("Anuluj", null)
                .show());
        Ui.add(root, reset, 6);
    }

    private void editTemplate(int n) {
        int[] t = plan.getTemplate(n);
        String[] items = new String[t.length];
        for (int i = 0; i < t.length; i++) items[i] = "Tabletka " + (i + 1) + ":  " + Plan.hmShort(t[i]);
        new AlertDialog.Builder(this)
                .setTitle(Plan.tablets(n) + " – wybierz godzinę do zmiany")
                .setItems(items, (d, which) -> {
                    int cur = ((t[which] % 1440) + 1440) % 1440;
                    new TimePickerDialog(this, (view, h, min) -> {
                        plan.applyTimeToAll(n, which, h * 60 + min);
                        AlarmScheduler.reschedule(this);
                        Toast.makeText(this, "Zmieniono dla wszystkich dni z " + Plan.tablets(n),
                                Toast.LENGTH_SHORT).show();
                        render();
                    }, cur / 60, cur % 60, true).show();
                })
                .setNegativeButton("Zamknij", null)
                .show();
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        }
    }
}
