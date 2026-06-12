package com.studyroom.app.ui.fragment;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.studyroom.app.util.AppSettingsManager;

/**
 * Fragment 基类：在 onViewCreated/onResume 中绑定多语言文案，语言切换时自动刷新。
 */
public abstract class BaseFragment extends Fragment {
    private String appliedLanguage;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        appliedLanguage = AppSettingsManager.get().getLanguage();
        bindLocalizedTexts(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() == null) {
            return;
        }
        String currentLanguage = AppSettingsManager.get().getLanguage();
        if (appliedLanguage != null && !appliedLanguage.equals(currentLanguage)) {
            appliedLanguage = currentLanguage;
            bindLocalizedTexts(getView());
        }
    }

    /** 子类实现：将布局控件文本设为当前语言。 */
    protected abstract void bindLocalizedTexts(@NonNull View view);
}
