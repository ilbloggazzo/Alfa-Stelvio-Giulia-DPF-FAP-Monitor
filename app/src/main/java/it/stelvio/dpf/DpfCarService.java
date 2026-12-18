package it.stelvio.dpf;

import com.google.android.apps.auto.sdk.CarActivity;
import com.google.android.apps.auto.sdk.CarActivityService;

public final class DpfCarService extends CarActivityService {
    @Override public Class<? extends CarActivity> getCarActivity() {
        return FapProjection.class;
    }
}
