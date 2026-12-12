package raccoonman.reterraforged.concurrent.cache;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.concurrent.cache.map.LongMap;
import raccoonman.reterraforged.concurrent.cache.map.StampedLongMap;

class CacheTest {
	@Test
	void expiryRecoversWhenOnePollThrows() throws InterruptedException {
		AtomicBoolean first = new AtomicBoolean(true);
		CountDownLatch subsequentPoll = new CountDownLatch(1);
		LongMap<ExpiringEntry> map = StampedLongMap.unbounded(1);
		try (Cache<ExpiringEntry> cache = new Cache<>(1, 0, 10, TimeUnit.MILLISECONDS, capacity -> map)) {
			cache.computeIfAbsent(1L, key -> () -> {
				if (first.getAndSet(false)) {
					throw new IllegalStateException("temporary failure");
				}
				subsequentPoll.countDown();
				return 0;
			});
			assertTrue(subsequentPoll.await(2, TimeUnit.SECONDS));
		}
	}
}
