package com.underworld.mod.core;

import com.underworld.mod.core.AnimationController.Gesture;
import java.util.ArrayList;
import java.util.List;

/** Dialogue turns built from live resident data; choices change relationships. */
public final class Conversation {
   private Conversation() {}

   public enum Emotion { NEUTRAL, HAPPY, ANGRY, NERVOUS, CONFUSED, SERIOUS }
   public record Choice(String id, String label) {}
   public record Turn(String line, Emotion emotion, Gesture gesture, String about, List<Choice> choices, boolean end) {}

   public static Turn open(Simulation s, int id) {
      Npc n = s.npc(id);
      String line = s.talk(id);
      Relationship.Level lv = s.relation(0, id).level();
      Emotion e = lv == Relationship.Level.RIVAL || n.mood == Types.Mood.ANGRY || n.mood == Types.Mood.FRUSTRATED ? Emotion.ANGRY
         : n.has(Types.Trait.SHY) ? Emotion.NERVOUS : n.mood == Types.Mood.HAPPY ? Emotion.HAPPY : Emotion.NEUTRAL;
      Gesture g = e == Emotion.ANGRY ? Gesture.ANGRY : e == Emotion.NERVOUS ? Gesture.NERVOUS : Gesture.GREET;
      return turn(s, id, line, e, g, false);
   }

   public static Turn choose(Simulation s, int id, String choice) {
      Npc n = s.npc(id);
      Relationship r = s.relation(0, id);
      boolean rival = r.level() == Relationship.Level.RIVAL;
      switch (choice) {
         case "chat" -> {
            if (rival) return turn(s, id, "Why would I chat with you?", Emotion.ANGRY, Gesture.SHAKE, false);
            if (!n.remembers("smalltalk")) { r.interact(1.0); n.remember("smalltalk", 2, s.minute, 1); }
            String line = n.hunger > 60 ? "Honestly? I'm starving." : n.energy < 35 ? "I could sleep standing up."
               : n.happiness > 65 ? "Pretty good day, actually." : "The city never slows down, does it?";
            return turn(s, id, line, n.happiness > 65 ? Emotion.HAPPY : Emotion.NEUTRAL, n.happiness > 65 ? Gesture.HAPPY : Gesture.TALK, false);
         }
         case "work" -> {
            return turn(s, id, "I'm " + job(n.job) + ". Right now I'm " + n.activity.name().toLowerCase().replace('_', ' ') + ".",
               Emotion.NEUTRAL, Gesture.EXPLAIN, false);
         }
         case "pizza" -> {
            String f = n.favourite.name().toLowerCase();
            if (n.remembers("bad_meal")) return turn(s, id, "After that last one? I'm not sure.", Emotion.ANGRY, Gesture.SHAKE, false);
            if (s.shop.price.get(n.favourite) > n.favourite.basePrice + 3)
               return turn(s, id, "For " + f + "? At your prices? I don't get it.", Emotion.CONFUSED, Gesture.CONFUSED, false);
            return turn(s, id, "I'd never say no to a good " + f + ".", Emotion.HAPPY, Gesture.NOD, false);
         }
         case "hire" -> {
            if (r.level() == Relationship.Level.STRANGER)
               return turn(s, id, "Work for you? I barely know you.", Emotion.CONFUSED, Gesture.CONFUSED, false);
            return s.hire(id) ? turn(s, id, "Deal. I'll be at the shop for my shift.", Emotion.HAPPY, Gesture.HAPPY, false)
               : turn(s, id, "Sorry, that won't work.", Emotion.SERIOUS, Gesture.SHAKE, false);
         }
         case "raise" -> {
            return s.giveRaise(id) ? turn(s, id, "A raise? Thank you!", Emotion.HAPPY, Gesture.HAPPY, false)
               : turn(s, id, "I don't work for you.", Emotion.CONFUSED, Gesture.CONFUSED, false);
         }
         case "rude" -> {
            r.interact(-3.0);
            n.feel(Types.Mood.ANGRY, s.minute, 120);
            return turn(s, id, "Excuse me?! Watch your mouth.", Emotion.ANGRY, Gesture.ANGRY, false);
         }
         default -> {
            return turn(s, id, rival ? "Good." : "See you around.", rival ? Emotion.ANGRY : Emotion.NEUTRAL, rival ? Gesture.SHAKE : Gesture.GREET, true);
         }
      }
   }

   private static String job(Types.Job j) {
      return switch (j) {
         case OFFICE -> "an office worker"; case SHOPKEEPER -> "a shopkeeper"; case STUDENT -> "a student";
         case WAREHOUSE -> "a mechanic at the warehouse"; case RESTAURANT -> "a restaurant worker"; case POLICE -> "a police officer";
         case NIGHT -> "on night shifts"; case UNEMPLOYED -> "between jobs"; case RETIRED -> "retired";
      };
   }

   private static Turn turn(Simulation s, int id, String line, Emotion e, Gesture g, boolean end) {
      Npc n = s.npc(id);
      Relationship r = s.relation(0, id);
      String about = job(n.job) + " | " + r.level().name().toLowerCase().replace('_', ' ')
         + (r.familiarity >= 20 ? " | likes " + n.favourite.name().toLowerCase() : "");
      List<Choice> c = new ArrayList<>();
      if (!end) {
         c.add(new Choice("chat", "How's your day?"));
         c.add(new Choice("work", "What do you do?"));
         c.add(new Choice("pizza", "Fancy a pizza?"));
         if (s.shop.staffFor(id) != null) c.add(new Choice("raise", "Give a raise (+10/day)"));
         else if (n.job != Types.Job.POLICE && id != s.underground.contact && s.shop.staff.size() < 4) c.add(new Choice("hire", "Want a job?"));
         c.add(new Choice("rude", "Move along."));
         c.add(new Choice("bye", "Goodbye."));
      }
      return new Turn(line, e, g, about, c, end);
   }
}
