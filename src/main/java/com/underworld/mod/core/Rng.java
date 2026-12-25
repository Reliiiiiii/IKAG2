package com.underworld.mod.core;

public final class Rng {
   long state;

   public Rng(long seed) {
      this.state = seed;
   }

   public long next() {
      long z = this.state += -7046029254386353131L;
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }

   public int nextInt(int bound) {
      return (int)Math.floorMod(this.next(), (long)bound);
   }

   public boolean chance(double p) {
      return (double)(this.next() >>> 11) * 1.110223E-16F < p;
   }
}
