package parkingbookingsystem;

import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

final class SwingRequest {
    private SwingRequest() {}

    static <T> void run(Component owner, Callable<T> request, Consumer<T> success, Runnable finished) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return request.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (owner.isDisplayable()) success.accept(result);
                } catch (ExecutionException exception) {
                    if (owner.isDisplayable()) {
                        Throwable error = exception.getCause();
                        JOptionPane.showMessageDialog(owner, error instanceof IllegalArgumentException
                                ? error.getMessage() : "Không hoàn tất được thao tác. Kiểm tra kết nối và thử lại.",
                                "Parking Booking", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.run();
                }
            }
        }.execute();
    }
}
