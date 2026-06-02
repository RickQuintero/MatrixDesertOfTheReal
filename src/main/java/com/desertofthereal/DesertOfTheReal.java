package com.desertofthereal;

import com.desertofthereal.setup.Registration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(DesertOfTheReal.MODID)
public class DesertOfTheReal {

    public static final String MODID = "desert_of_the_real";

    public DesertOfTheReal(ModContainer container, IEventBus bus) {
        Registration.init(bus);
    }
}
