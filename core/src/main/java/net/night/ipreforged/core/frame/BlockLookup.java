package net.night.ipreforged.core.frame;

@FunctionalInterface
public interface BlockLookup {

    BlockKind classify(int x, int y, int z);
}
