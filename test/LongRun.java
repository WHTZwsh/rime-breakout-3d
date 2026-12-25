import com.rimebreakout.GameCore;
public class LongRun {
  public static void main(String[] a) {
    GameCore g = new GameCore();
    int frames = 0;
    float maxY = 0, maxSpeed = 0;
    while (frames < 60 * 1800 && g.level < 6) {
      boolean action = g.state == GameCore.STATE_READY;
      g.update(1f/60f, g.ballPos[0], action);
      frames++;
      if (g.state == GameCore.STATE_PLAYING) {
        float[] v = g.world().getVelocity(g.ballId());
        float sp = (float)Math.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]);
        maxSpeed = Math.max(maxSpeed, sp); maxY = Math.max(maxY, g.ballPos[1]);
      }
      if (g.state == GameCore.STATE_GAME_OVER) { System.out.println("GAME OVER unexpectedly at level " + g.level + " t=" + frames/60f); return; }
    }
    System.out.printf("reached level=%d lives=%d score=%d t=%.1fs bricksLeft=%d maxBallY=%.3f maxSpeed=%.2f%n", g.level, g.lives, g.score, frames/60f, g.remaining, maxY, maxSpeed);
  }
}
