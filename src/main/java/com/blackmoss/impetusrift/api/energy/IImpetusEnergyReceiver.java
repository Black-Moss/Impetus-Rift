package com.blackmoss.impetusrift.api.energy;

public interface IImpetusEnergyReceiver {
    long receiveEnergy(long maxReceive, boolean simulate);
}