import com.underworld.mod.core.*;
import java.util.*;
public class CoreTest {
  static int checks; static void ok(boolean c,String m){checks++; if(!c) throw new AssertionError(m);}
  public static void main(String[] a){
    CityPlan city=new CityPlan(); int pizza=city.first(CityPlan.Kind.PIZZA).door();
    for(CityPlan.Kind k:CityPlan.Kind.values()) ok(!city.ofKind(k).isEmpty(),"missing "+k);
    for(CityPlan.Lot l:city.lots) ok(l.door()==pizza||!city.path(pizza,l.door(),Set.of()).isEmpty(),"unreachable "+l.name());
    long served=0; int maxDining=0,orders=0;
    for(long seed=1;seed<=10;seed++){
      Simulation s=Simulation.create(seed,30);
      for(int i=0;i<1440*30;i++){ s.step();
        if(i%200==0) for(Types.Pizza p:Types.Pizza.values()) if(s.shop.stock.get(p)<5) s.shop.restock(p,5);
        if(i%3==0) s.cook(2,50);
        maxDining=Math.max(maxDining,(int)s.npcs.stream().filter(n->n.activity==Types.Activity.DINING&&n.node==pizza).count());
      }
      for(var r:s.shop.reports) served+=r.served();
      Simulation t=SaveCodec.load(SaveCodec.save(s));
      for(Npc n:s.npcs) ok(Appearance.skin(s,n.id)==Appearance.skin(t,n.id),"skin changed on reload");
      ok(Arrays.equals(SaveCodec.save(s),SaveCodec.save(t)),"save roundtrip");
      Set<Integer> skins=new HashSet<>(); for(Npc n:s.npcs) skins.add(Appearance.skin(s,n.id)); ok(skins.size()>=10,"variety "+skins.size());
      for(Npc n:s.npcs){ var turn=Conversation.open(s,n.id); ok(!turn.choices().isEmpty(),"no choices");
        for(var c:turn.choices()){ var r=Conversation.choose(s,n.id,c.id()); ok(!r.line().isEmpty(),"empty line"); } }
    }
    ok(served>100,"customers not served: "+served); ok(maxDining>0,"no diners");
    for(var g:AnimationController.Gesture.values()){ boolean moved=false;
      for(int t=0;t<g.ticks+10;t++){ var p=AnimationController.pose(g,t,t,3); var idle=AnimationController.pose(AnimationController.Gesture.NONE,t,t,3);
        ok(Math.abs(p.rightPitch)<3.2&&Math.abs(p.headYaw)<1.2,"joint range "+g);
        if(Math.abs(p.rightPitch-idle.rightPitch)+Math.abs(p.headPitch-idle.headPitch)+Math.abs(p.headYaw-idle.headYaw)+Math.abs(p.headRoll-idle.headRoll)>0.2) moved=true;}
      ok(moved||g==AnimationController.Gesture.NONE,"gesture does nothing "+g);
    }
    System.out.println("PASS checks="+checks+" served="+served+" maxDiners="+maxDining);
  }
}
