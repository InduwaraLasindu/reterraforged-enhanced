package raccoonman.reterraforged.concurrent;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import raccoonman.reterraforged.RTFCommon;

/**
 * Serial background exports, with at most one pending request per screen. Results from old requests are discarded.
 * In the game, submit, cancel and result callbacks all run on the render thread.
 */
public final class LatestTask<T> {
	private static final AtomicInteger THREADS = new AtomicInteger();
	private static final ThreadPoolExecutor SHARED = new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), (runnable) -> {
		Thread thread = new Thread(runnable, "RTF export #" + THREADS.getAndIncrement());
		thread.setDaemon(true);
		return thread;
	});
	static {
		SHARED.allowCoreThreadTimeOut(true);
	}

	private final Executor worker;
	private final Executor callbacks;
	private Request<T> latest;
	private Request<T> pending;
	private boolean workerScheduled;

	public LatestTask(Executor callbacks) {
		this(SHARED, callbacks);
	}

	public LatestTask(Executor worker, Executor callbacks) {
		this.worker = worker;
		this.callbacks = callbacks;
	}

	// done gets the result or the error on the callbacks executor. discard disposes unpublished results.
	public void submit(Work<T> work, Consumer<? super T> discard, BiConsumer<? super T, ? super Exception> done) {
		synchronized (this) {
			this.latest = this.pending = new Request<>(work, discard, done);
			if (this.workerScheduled) {
				return;
			}
			this.workerScheduled = true;
		}
		this.schedule();
	}

	public synchronized void cancel() {
		this.latest = this.pending = null;
	}

	public synchronized boolean isBusy() {
		return this.latest != null;
	}

	private void schedule() {
		AtomicBoolean started = new AtomicBoolean();
		try {
			this.worker.execute(() -> {
				started.set(true);
				this.drain();
			});
		} catch (RejectedExecutionException error) {
			if (started.get()) {
				throw error;
			}
			Request<T> rejected;
			synchronized (this) {
				rejected = this.pending;
				this.pending = null;
				this.workerScheduled = false;
			}
			if (rejected != null) {
				this.dispatch(rejected, null, error);
			}
		}
	}

	private synchronized Request<T> takePending() {
		Request<T> request = this.pending;
		this.pending = null;
		if (request == null) {
			this.workerScheduled = false;
		}
		return request;
	}

	private void drain() {
		Request<T> request;
		while ((request = this.takePending()) != null) {
			try {
				this.run(request);
			} catch (Error | RuntimeException error) {
				this.settle(request);
				boolean restart;
				synchronized (this) {
					restart = this.pending != null;
					this.workerScheduled = restart;
				}
				if (restart) {
					this.schedule();
				}
				throw error;
			}
		}
	}

	private void run(Request<T> request) {
		if (!this.isLatest(request)) {
			return;
		}
		T result = null;
		Exception failure = null;
		try {
			result = request.work().run();
		} catch (Exception e) {
			failure = e;
		} catch (LinkageError | AssertionError | StackOverflowError e) {
			failure = new ExecutionException(e.toString(), e);
		}
		this.dispatch(request, result, failure);
	}

	private void dispatch(Request<T> request, T result, Exception error) {
		if (!this.isLatest(request)) {
			discard(request, result);
			return;
		}
		AtomicBoolean started = new AtomicBoolean();
		try {
			this.callbacks.execute(() -> {
				started.set(true);
				if (this.settle(request)) {
					request.done().accept(result, error);
				} else {
					discard(request, result);
				}
			});
		} catch (RejectedExecutionException rejected) {
			if (started.get()) {
				throw rejected;
			}
			this.settle(request);
			discard(request, result);
			RTFCommon.LOGGER.warn("Could not deliver the export result", rejected);
		}
	}

	private synchronized boolean isLatest(Request<T> request) {
		return this.latest == request;
	}

	private synchronized boolean settle(Request<T> request) {
		if (this.latest != request) {
			return false;
		}
		this.latest = null;
		return true;
	}

	private static <T> void discard(Request<T> request, T result) {
		if (result == null) {
			return;
		}
		try {
			request.discard().accept(result);
		} catch (RuntimeException e) {
			RTFCommon.LOGGER.warn("Could not throw away the result of an old export {}", result, e);
		}
	}

	private record Request<T>(Work<T> work, Consumer<? super T> discard, BiConsumer<? super T, ? super Exception> done) {
	}

	public interface Work<T> {
		T run() throws Exception;
	}
}
