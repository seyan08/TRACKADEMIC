package com.trackademic.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.trackademic.app.TrackademicApp;
import com.trackademic.app.model.User;

/**
 * Template for every tab. A subclass says which layout to use, finds its views in onBind,
 * and redraws itself in refresh(), which runs each time the screen is shown.
 */
public abstract class BaseFragment extends Fragment {

    @LayoutRes
    protected abstract int layoutRes();

    protected abstract void onBind(@NonNull View root);

    protected abstract void refresh();

    protected TrackademicApp app() {
        return (TrackademicApp) requireActivity().getApplication();
    }

    protected User user() {
        return app().getSession().getCurrentUser();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        View root = inflater.inflate(layoutRes(), container, false);
        onBind(root);
        Fonts.applyHeadings(root);
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (user() != null) refresh();
    }
}