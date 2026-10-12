package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StyleGoodsApiImplTest {
    private RedissonClient redisson;
    private RLock lock;
    private StyleGoodsApiImpl api;

    @BeforeEach
    void setUp() {
        redisson = mock(RedissonClient.class);
        lock = mock(RLock.class);
        api = new StyleGoodsApiImpl(redisson);
        when(redisson.getLock(RedisEnum.Key.STYLE_GOODS_SELECTION_LOCK.getCode(42L))).thenReturn(lock);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    @AfterEach
    void cleanUp() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.clear();
        Thread.interrupted();
    }

    @ParameterizedTest
    @ValueSource(ints = {TransactionSynchronization.STATUS_COMMITTED, TransactionSynchronization.STATUS_ROLLED_BACK})
    void holdsChannelLockUntilCommitOrRollback(int status) throws Exception {
        when(lock.tryLock(3, -1, TimeUnit.SECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);

        api.lockSelection(42L);

        verify(lock, never()).unlock();
        assertEquals(1, TransactionSynchronizationManager.getSynchronizations().size());
        TransactionSynchronizationManager.getSynchronizations().get(0).afterCompletion(status);
        verify(lock).unlock();
        verify(redisson).getLock(RedisEnum.Key.STYLE_GOODS_SELECTION_LOCK.getCode(42L));
    }

    @Test
    void rejectsMissingTransactionBeforeContactingRedis() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
        assertThrows(PlatformException.class, () -> api.lockSelection(42L));
        verifyNoInteractions(redisson, lock);
    }

    @Test
    void rejectsMissingChannelBeforeContactingRedis() {
        assertThrows(PlatformException.class, () -> api.lockSelection(null));
        verifyNoInteractions(redisson, lock);
    }

    @Test
    void rejectsLockContentionWithoutUnlockingAnotherOwner() throws Exception {
        when(lock.tryLock(3, -1, TimeUnit.SECONDS)).thenReturn(false);
        assertThrows(PlatformException.class, () -> api.lockSelection(42L));
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
        verify(lock, never()).unlock();
    }

    @Test
    void restoresInterruptWithoutRegisteringCompletion() throws Exception {
        when(lock.tryLock(3, -1, TimeUnit.SECONDS)).thenThrow(new InterruptedException());
        assertThrows(PlatformException.class, () -> api.lockSelection(42L));
        assertTrue(Thread.currentThread().isInterrupted());
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
        verify(lock, never()).unlock();
    }
}
