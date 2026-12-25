package com.underworld.mod;

import com.underworld.mod.core.SaveCodec;
import com.underworld.mod.core.Simulation;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import org.slf4j.LoggerFactory;

public class SimState extends PersistentState {
   public Simulation sim;
   public byte[] unreadable;
   public long lastTime;
   public long ticks;

   public static SimState get(MinecraftServer server) {
      return server.getOverworld().getPersistentStateManager().getOrCreate(SimState::read, SimState::new, "underworld_manhattan");
   }

   private static SimState read(NbtCompound nbt) {
      SimState s = new SimState();
      if (nbt.contains("sim")) {
         byte[] data = nbt.getByteArray("sim");
         try {
            s.sim = SaveCodec.load(data);
         } catch (RuntimeException e) {
            s.unreadable = data;
            LoggerFactory.getLogger("underworld").error("City save is unreadable; keeping it untouched", e);
         }
      }
      s.lastTime = nbt.getLong("lastTime");
      s.ticks = nbt.getLong("ticks");
      return s;
   }

   @Override
   public NbtCompound writeNbt(NbtCompound nbt) {
      if (sim != null) nbt.putByteArray("sim", SaveCodec.save(sim));
      else if (unreadable != null) nbt.putByteArray("sim", unreadable);
      nbt.putLong("lastTime", lastTime);
      nbt.putLong("ticks", ticks);
      return nbt;
   }
}
