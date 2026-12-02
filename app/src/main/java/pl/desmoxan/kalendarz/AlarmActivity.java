package pl.desmoxan.kalendarz;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Pelnoekranowy alarm jak w budziku: zielony "Wzięta" albo "Pomiń i dodaj na koniec dnia". */
public class AlarmActivity extends Activity {

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = Ui.vbox(this);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xFFE3F2FD);
        int p = Ui.dp(this, 24);
        root.setPadding(p, p, p, p);
        setContentView(root);
        render();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render();
    }

    private void render() {
        root.removeAllViews();
        int day = getIntent().getIntExtra("day", -1);
        int id = getIntent().getIntExtra("id", -1);

        Ui.add(root, center(Ui.text(this, "💊", 64, Ui.TEXT, false)), 0);

        if (day < 0) {
            Ui.add(root, center(Ui.text(this, "Test alarmu", 30, Ui.DARK_BLUE, true)), 12);
            Ui.add(root, center(Ui.text(this, "Alarm działa poprawnie.", 18, Ui.TEXT, false)), 8);
            Button ok = Ui.button(this, "Zamknij", Ui.GREEN);
            ok.setTextSize(22);
            ok.setOnClickListener(v -> {
                stopRinging();
                finish();
            });
            Ui.add(root, ok, 40);
            return;
        }

        Plan plan = new Plan(this);
        if (plan.getStart() == null || day >= Plan.DAYS) {
            stopRinging();
            finish();
            return;
        }
        Plan.Day d = plan.getDay(day);
        Plan.Dose x = d.byId(id);
        if (x == null || x.s != Plan.PLANNED) {
            Ui.add(root, center(Ui.text(this, "Ta tabletka jest już odhaczona.", 20, Ui.TEXT, true)), 12);
            Button close = Ui.button(this, "Zamknij", Ui.GREY);
            close.setOnClickListener(v -> {
                stopRinging();
                finish();
            });
            Ui.add(root, close, 30);
            return;
        }

        Ui.add(root, center(Ui.text(this, "Czas na tabletkę", 28, Ui.DARK_BLUE, true)), 12);
        Ui.add(root, center(Ui.text(this, Plan.hm(x.m), 56, Ui.TEXT, true)), 4);
        Ui.add(root, center(Ui.text(this, "Tabletka " + Plan.ordinal(d, x) + " z " + Plan.COUNTS[day]
                + "  ·  Dzień " + (day + 1) + " z " + Plan.DAYS, 18, Ui.GREY, false)), 4);

        Button take = Ui.button(this, "✓  TABLETKA WZIĘTA", Ui.GREEN);
        take.setTextSize(24);
        take.setMinHeight(Ui.dp(this, 96));
        take.setOnClickListener(v -> {
            plan.take(day, id);
            AlarmScheduler.afterAction(this);
            Toast.makeText(this, "Zapisano. Brawo!", Toast.LENGTH_SHORT).show();
            finish();
        });
        Ui.add(root, take, 40);

        int nm = plan.previewMoveTime(day, id);
        Button skip = Ui.button(this, "Pomiń – dodaj na koniec dnia (" + Plan.hm(nm) + ")", Ui.GREY);
        skip.setTextSize(17);
        skip.setMinHeight(Ui.dp(this, 64));
        skip.setOnClickListener(v -> {
            int m = plan.moveToEnd(day, id);
            AlarmScheduler.afterAction(this);
            if (m >= 0) Toast.makeText(this, "Przesunięto na " + Plan.hm(m), Toast.LENGTH_LONG).show();
            finish();
        });
        Ui.add(root, skip, 16);
    }

    private android.widget.TextView center(android.widget.TextView t) {
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void stopRinging() {
        AlarmScheduler.afterAction(this);
    }
}
