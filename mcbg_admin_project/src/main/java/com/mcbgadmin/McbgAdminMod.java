package com.mcbgadmin;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(McbgAdminMod.MODID)
public class McbgAdminMod {
    public static final String MODID = "mcbg_admin";
    public static final Logger LOGGER = LogUtils.getLogger();

    public McbgAdminMod() {
        LOGGER.info("[MCBG Admin] loaded");
    }
}
