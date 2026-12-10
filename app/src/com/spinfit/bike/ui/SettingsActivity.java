package com.spinfit.bike.ui;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import com.spinfit.bike.app.Settings;

public final class SettingsActivity extends Activity {
    private static final int MIN_FTP = 50;
    private static final int MAX_FTP = 500;
    private EditText ftp;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Settings settings = new Settings(this);
        LinearLayout root = Ui.root(this);
        root.addView(Ui.topBar(this, "训练设置", this::finish));
        root.addView(Ui.title(this, "骑行参数"));
        root.addView(Ui.sub(this, "训练参数只影响之后开始的课程。进行中的骑行可在训练页调整阻力。"));
        Ui.gap(this, root, 24);

        LinearLayout card = Ui.card(this);
        card.addView(Ui.tv(this, "FTP 功能阈值功率", 16, Ui.TEXT, true));
        Ui.gap(this, card, 8);
        card.addView(Ui.sub(this, "用于换算课程的参考功率。未知时可按体感骑行。"));
        Ui.gap(this, card, 12);
        LinearLayout field = Ui.row(this);
        ftp = new EditText(this);
        ftp.setText(String.valueOf(settings.ftpW()));
        ftp.setTextSize(22);
        ftp.setTextColor(Ui.TEXT);
        ftp.setInputType(InputType.TYPE_CLASS_NUMBER);
        ftp.setSingleLine(true);
        ftp.setSelectAllOnFocus(true);
        ftp.setContentDescription("FTP 功能阈值功率，范围 50 到 500 瓦");
        ftp.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        Ui.surface(ftp, Ui.BG, 12);
        Ui.weight(field, ftp);
        field.addView(Ui.sub(this, "  W"));
        card.addView(field);
        Ui.gap(this, card, 16);
        card.addView(Ui.sub(this, "分段课程默认自动调阻，自由骑行由你调节。骑行中可随时手动接管。"));
        Ui.add(this, root, card, 20);

        Button save = Ui.primary(this, "保存设置");
        save.setOnClickListener(v -> saveFtp(settings));
        Ui.add(this, root, save, 20);
        root.addView(Ui.sub(this, "训练记录仅保存在本机。正常关闭或更新应用会保留记录，卸载应用会删除本地记录。"));
        Ui.screen(this, root, null);
    }

    private void saveFtp(Settings settings) {
        int watts;
        try {
            watts = Integer.parseInt(ftp.getText().toString());
        } catch (NumberFormatException error) {
            watts = 0;
        }
        if (watts < MIN_FTP || watts > MAX_FTP) {
            ftp.setError("请输入 50–500 之间的整数");
            ftp.requestFocus();
            return;
        }
        settings.setFtpW(watts);
        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show();
        finish();
    }
}
