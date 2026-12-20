package lessons.lesson3;

import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import androidx.annotation.RequiresApi;

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
public class ImeBackHelper {

    public static OnBackInvokedCallback create(Runnable onBack) {
        return onBack::run;
    }

    public static void register(InputMethodService service, OnBackInvokedCallback callback) {
        service.getWindow().getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
    }

    public static void unregister(InputMethodService service, OnBackInvokedCallback callback) {
        service.getWindow().getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(callback);
    }
}
