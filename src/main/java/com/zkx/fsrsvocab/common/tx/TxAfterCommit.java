package com.zkx.fsrsvocab.common.tx;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 事务提交后执行的最小辅助类。
 *
 * <p>约定（Batch 6A）：所有「写 -> 广播」流程必须保证广播在 DB 事务提交<b>之后</b>执行。
 *
 * <p>行为：
 * <ul>
 *   <li>若当前有事务同步，则注册 afterCommit 回调。</li>
 *   <li>否则（无事务）立即执行。</li>
 * </ul>
 */
public final class TxAfterCommit {

    private TxAfterCommit() {}

    public static void run(Runnable action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            // 无外层事务，直接执行
            action.run();
        }
    }
}
