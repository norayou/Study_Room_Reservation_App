package com.studyroom.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.studyroom.app.R;
import com.studyroom.app.api.ApiException;
import com.studyroom.app.api.AuthApi;
import com.studyroom.app.api.AuthResult;
import com.studyroom.app.util.DataSync;
import com.studyroom.app.util.PrefsHelper;

/**
 * 登录页：校验表单后调用 {@link com.studyroom.app.api.AuthApi}，成功则持久化 Token 并进入主页。
 */
public class LoginActivity extends BaseActivity {
    private static final String TAG = "LoginActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PrefsHelper prefs = new PrefsHelper(this);
        if (prefs.isLoggedIn() && prefs.isAutoLogin()) {
            attemptAutoLogin(prefs);
            return;
        }
        showLoginForm(prefs);
    }

    /** 自动登录前先向服务端校验/刷新 Token，失败则回退到登录表单。 */
    private void attemptAutoLogin(PrefsHelper prefs) {
        setContentView(R.layout.activity_login);
        bindTexts();
        Button btnLogin = findViewById(R.id.btnLogin);
        btnLogin.setEnabled(false);
        new Thread(() -> {
            try {
                AuthResult result = AuthApi.refresh(prefs.getToken());
                prefs.setToken(result.token);
                prefs.saveUserProfile(result.userId, result.account, result.displayName);
                DataSync.syncAll(result.token);
                runOnUiThread(() -> {
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                });
            } catch (ApiException e) {
                Log.w(TAG, "Auto-login token invalid", e);
                runOnUiThread(() -> {
                    prefs.setAutoLogin(false);
                    prefs.setToken("");
                    Toast.makeText(this, t("login.sessionExpired"), Toast.LENGTH_SHORT).show();
                    showLoginForm(prefs);
                });
            } catch (Exception e) {
                Log.w(TAG, "Auto-login failed", e);
                runOnUiThread(() -> {
                    prefs.setAutoLogin(false);
                    Toast.makeText(this, t("login.networkError"), Toast.LENGTH_SHORT).show();
                    showLoginForm(prefs);
                });
            }
        }).start();
    }

    private void showLoginForm(PrefsHelper prefs) {
        setContentView(R.layout.activity_login);
        bindTexts();
        EditText etAccount = findViewById(R.id.etAccount);
        EditText etPassword = findViewById(R.id.etPassword);
        CheckBox cbRemember = findViewById(R.id.cbRemember);
        CheckBox cbAutoLogin = findViewById(R.id.cbAutoLogin);
        Button btnLogin = findViewById(R.id.btnLogin);
        cbAutoLogin.setChecked(prefs.isAutoLogin());
        String savedAccount = prefs.getAccount();
        if (!savedAccount.isEmpty()) {
            etAccount.setText(savedAccount);
            cbRemember.setChecked(true);
        }
        btnLogin.setOnClickListener(v -> {
            String account = etAccount.getText().toString().trim();
            String password = etPassword.getText().toString();
            if (account.isEmpty()) {
                Toast.makeText(this, t("login.accountRequired"), Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(this, t("register.passwordShort"), Toast.LENGTH_SHORT).show();
                return;
            }
            btnLogin.setEnabled(false);
            new Thread(() -> {
                try {
                    AuthResult result = AuthApi.login(account, password);
                    runOnUiThread(() -> onLoginSuccess(prefs, result, account, cbRemember.isChecked(),
                            cbAutoLogin.isChecked()));
                } catch (ApiException e) {
                    runOnUiThread(() -> {
                        btnLogin.setEnabled(true);
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        btnLogin.setEnabled(true);
                        Toast.makeText(this, t("login.networkError"), Toast.LENGTH_LONG).show();
                    });
                }
            }).start();
        });
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    /** 保存登录态与偏好，并拉取订单/收藏后再跳转主页。 */
    private void onLoginSuccess(PrefsHelper prefs, AuthResult result, String account,
                                boolean remember, boolean autoLogin) {
        prefs.setToken(result.token);
        prefs.saveUserProfile(result.userId, result.account, result.displayName);
        if (remember) {
            prefs.setAccount(account);
        } else {
            prefs.setAccount("");
        }
        prefs.setAutoLogin(autoLogin);
        new Thread(() -> {
            try {
                DataSync.syncAll(result.token);
            } catch (Exception e) {
                Log.w(TAG, "Post-login data sync failed", e);
            }
            runOnUiThread(() -> {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.tvLoginTitle) != null) {
            bindTexts();
        }
    }

    /** 将布局中的静态控件文案绑定为多语言（布局 XML 中文案留空或作占位）。 */
    private void bindTexts() {
        TextView tvTitle = findViewById(R.id.tvLoginTitle);
        if (tvTitle == null) {
            return;
        }
        ((TextView) findViewById(R.id.tvLoginTitle)).setText(t("login.title"));
        ((TextView) findViewById(R.id.tvLoginSubtitle)).setText(t("login.subtitle"));
        ((TextView) findViewById(R.id.tvAccountLabel)).setText(t("login.account"));
        ((TextView) findViewById(R.id.tvPasswordLabel)).setText(t("login.password"));
        ((CheckBox) findViewById(R.id.cbRemember)).setText(t("login.remember"));
        ((CheckBox) findViewById(R.id.cbAutoLogin)).setText(t("login.autoLogin"));
        ((Button) findViewById(R.id.btnLogin)).setText(t("login.button"));
        ((TextView) findViewById(R.id.tvNoAccount)).setText(t("login.noAccount"));
        ((TextView) findViewById(R.id.tvRegister)).setText(t("login.register"));
    }
}
