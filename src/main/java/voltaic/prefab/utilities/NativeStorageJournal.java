package voltaic.prefab.utilities;

import java.util.function.*;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

/** Keep tentative values detached from observers until the outermost transaction commits. */
public final class NativeStorageJournal<S> extends SnapshotJournal<S> {
    private final Supplier<S> read;
    private final Consumer<S> apply;
    private final Function<S,S> copy;
    private final BiPredicate<S,S> equal;
    private S shadow;
    private boolean initialized;
    public NativeStorageJournal(Supplier<S> read,Consumer<S> apply,Function<S,S> copy,BiPredicate<S,S> equal) {
        this.read=read;this.apply=apply;this.copy=copy;this.equal=equal;
    }
    public S current(){if(isInTransaction()&&initialized)return shadow;if(!isInTransaction()){shadow=null;initialized=false;}return read.get();}
    public void replace(S value){if(!isInTransaction())throw new IllegalStateException("No active storage transaction");shadow=copy.apply(value);}
    @Override public void updateSnapshots(net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
        if(!isInTransaction()){shadow=null;initialized=false;}
        super.updateSnapshots(transaction);
    }
    @Override protected S createSnapshot(){S snapshot=copy.apply(current());if(!initialized){shadow=copy.apply(snapshot);initialized=true;}return snapshot;}
    @Override protected void revertToSnapshot(S snapshot){shadow=copy.apply(snapshot);initialized=true;}
    @Override protected void onRootCommit(S original){S committed=shadow;shadow=null;initialized=false;if(!equal.test(original,committed))apply.accept(copy.apply(committed));}
}
