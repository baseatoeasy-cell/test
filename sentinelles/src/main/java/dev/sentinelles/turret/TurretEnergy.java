package dev.sentinelles.turret;

import net.minecraftforge.energy.EnergyStorage;

/** Forge Energy buffer: accepts FE from cables (Mekanism, Powah, Thermal...), never gives it back. */
public class TurretEnergy extends EnergyStorage {

    private final Runnable onChange;

    public TurretEnergy(int capacity, Runnable onChange) {
        super(capacity, capacity, 0);
        this.onChange = onChange;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = super.receiveEnergy(maxReceive, simulate);
        if (received > 0 && !simulate) {
            onChange.run();
        }
        return received;
    }

    public boolean has(int amount) {
        return energy >= amount;
    }

    public void use(int amount) {
        energy = Math.max(0, energy - amount);
        onChange.run();
    }

    public void set(int amount) {
        energy = Math.max(0, Math.min(capacity, amount));
    }
}
