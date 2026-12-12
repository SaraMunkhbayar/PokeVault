package pokebase.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

import pokebase.db.DbErrors;

/**
 * Runs database work in the background so the window never freezes,
 * then hands the result (or the error) back on the Swing thread.
 */
public final class Async {

    /** Any piece of database work, e.g. () -> dao.search(text). */
    @FunctionalInterface
    public interface DbCall<T> {
        T call() throws Exception;
    }

    private Async() {
    }

    /** Runs work; on failure shows the friendly error message in a dialog. */
    public static <T> void run(Component parent, DbCall<T> work, Consumer<T> onSuccess) {
        run(parent, work, onSuccess, error -> showError(parent, "Something went wrong", error));
    }

    public static <T> void run(Component parent, DbCall<T> work, Consumer<T> onSuccess,
            Consumer<Throwable> onError) {
        parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                parent.setCursor(Cursor.getDefaultCursor());
                T result;
                try {
                    result = get();
                } catch (ExecutionException e) {
                    onError.accept(e.getCause());
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }

    /** The text a user should see for an error. */
    public static String message(Throwable error) {
        if (error instanceof SQLException sqlError) {
            return DbErrors.friendlyMessage(sqlError);
        }
        return error.getMessage() != null ? error.getMessage() : error.toString();
    }

    public static void showError(Component parent, String title, Throwable error) {
        error.printStackTrace(); // Full details go to the terminal for us developers.
        JOptionPane.showMessageDialog(parent, message(error), title, JOptionPane.ERROR_MESSAGE);
    }
}
