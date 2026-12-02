package pl.desmoxan.kalendarz;

import android.app.Activity;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.time.LocalDate;

/** Szczegoly jednego dnia: odhaczanie, przesuwanie, zmiana godzin. */
public class DayActivity extends Activity {

    private Plan plan;
    private LinearLayout root;
    private int dayIdx;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        plan = new Plan(this);
        dayIdx = getIntent().getIntExtra("day", 0);
        if (plan.getStart() == null || dayIdx < 0 || dayIdx >= Plan.DAYS) {
            finish();
            return;
        }
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
            getActionBar().setTitle("Dzień " + (dayIdx + 1));
        }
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
        if (root != null) render();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void render() {
        root.removeAllViews();
        LocalDate date = plan.dateOf(dayIdx);
        int n = Plan.COUNTS[dayIdx];
        Ui.add(root, Ui.text(this, "Dzień " + (dayIdx + 1) + " z " + Plan.DAYS, 24, Ui.DARK_BLUE, true), 0);
        Ui.add(root, Ui.text(this, date.format(Plan.DATE) + " (" + Plan.weekday(date) + ") · "
                + Plan.tablets(n), 16, Ui.GREY, false), 2);
        if (dayIdx < 5) {
            Ui.add(root, Ui.text(this, "Najpóźniej 5. dnia kuracji całkowicie przestań palić.",
                    14, Ui.ORANGE, false), 6);
        }
        Ui.add(root, Ui.text(this, "• Dotknij godziny, żeby ją zmienić – dla tego dnia albo dla wszystkich dni z "
                + Plan.tablets(n) + ".\n• „Na koniec dnia” – jeśli wiesz, że o tej porze nie weźmiesz "
                + "tabletki (np. drzemka), przesuń ją na " + Plan.duration(plan.getShiftMinutes())
                + " po ostatniej.", 14, Ui.GREY, false), 10);

        DoseViews.addDoseRows(this, plan, dayIdx, root, this::render);

        Button reset = Ui.button(this, "Przywróć domyślne godziny tego dnia", Ui.LIGHT_GREY);
        reset.setTextColor(Ui.TEXT);
        reset.setOnClickListener(v -> {
            plan.resetDayTimes(dayIdx);
            AlarmScheduler.reschedule(this);
            Toast.makeText(this, "Przywrócono godziny domyślne", Toast.LENGTH_SHORT).show();
            render();
        });
        Ui.add(root, reset, 20);
    }
}
