package com.blackmoss.impetusrift.api.energy;

import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class IntStateJournal extends SnapshotJournal<Integer> {
    private final IntSupplier getter;
    private final IntConsumer setter;
    private final Runnable commitCallback;

    public IntStateJournal(IntSupplier getter, IntConsumer setter, Runnable commitCallback) {
        this.getter = getter;
        this.setter = setter;
        this.commitCallback = commitCallback;
    }

    public void record(TransactionContext transaction) {
        updateSnapshots(transaction);
    }

    @Override
    protected Integer createSnapshot() {
        return getter.getAsInt();
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        //noinspection DataFlowIssue
        setter.accept(snapshot);
        commitCallback.run();
    }

    @Override
    protected void onRootCommit(Integer originalState) {
        commitCallback.run();
    }
}
