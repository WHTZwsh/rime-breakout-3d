import com.rimebreakout.GameCore;
public class Debug {
  public static void main(String[] a) {
    GameCore g = new GameCore();
    for (int i = 0; i < 7200; i++) {
      boolean action = g.state == GameCore.STATE_READY;
      float target = g.ballPos[0];
      g.update(1f/60f, target, action);
      if (i % 30 == 0) {
        float[] v = g.world().getVelocity(g.ballId());
        float[] w = g.world().getAngularVelocity(g.ballId());
        System.out.printf("%5.1fs st=%d ball=(%.2f,%.3f,%.2f) v=(%.2f,%.2f,%.2f) w=(%.1f,%.1f,%.1f) pad=%.2f rem=%d score=%d lives=%d%n", i/60f, g.state, g.ballPos[0], g.ballPos[1], g.ballPos[2], v[0],v[1],v[2], w[0],w[1],w[2], g.paddleX, g.remaining, g.score, g.lives);
      }
    }
  }
}
