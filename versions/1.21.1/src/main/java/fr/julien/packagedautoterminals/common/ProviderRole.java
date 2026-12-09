package fr.julien.packagedautoterminals.common;

import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.PackagingProviderBlockEntity;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;

public enum ProviderRole {
    PACKAGER(10), UNPACKAGER(9), COMPLETE(0), UNKNOWN(-1);

    public final int holderSlot;

    ProviderRole(int holderSlot) {
        this.holderSlot = holderSlot;
    }

    public static ProviderRole of(Class<?> type) {
        if (PackagerBlockEntity.class.isAssignableFrom(type)) return PACKAGER;
        if (UnpackagerBlockEntity.class.isAssignableFrom(type)) return UNPACKAGER;
        if (PackagingProviderBlockEntity.class.isAssignableFrom(type)) return COMPLETE;
        return UNKNOWN;
    }

    public static ProviderRole fromOrdinal(int ordinal) {
        ProviderRole[] values = values();
        return ordinal < 0 || ordinal >= values.length ? UNKNOWN : values[ordinal];
    }

    /** Does this role expect a machine of the complementary role? */
    public boolean needsPartner() {
        return this == PACKAGER || this == UNPACKAGER;
    }

    /** Role expected on the other side, or {@code null} when this role is self-sufficient. */
    public ProviderRole partner() {
        if (this == PACKAGER) {
            return UNPACKAGER;
        }
        return this == UNPACKAGER ? PACKAGER : null;
    }
}
