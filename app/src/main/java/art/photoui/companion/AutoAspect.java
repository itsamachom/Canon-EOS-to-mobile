package art.photoui.companion;
/** Experimental calibrated border-pattern classifier. Never reports camera REC state.
 * UI/renderer share only these synchronized methods. Unknown patterns never force a switch.
 */
public final class AutoAspect {
    public static final int ROWS=64,SAMPLES=12;
    private final int[][] templates=new int[2][];private final int[] widths=new int[2],heights=new int[2],sum=new int[ROWS];
    private int learning=-1,count,learnW,learnH,candidate=-1,streak;private long last=-1,lastSwitch=-1;
    public synchronized void restore(int p,int[] rows,int w,int h){if(p<0||p>1)return;templates[p]=valid(rows)&&w>0&&h>0?rows.clone():null;widths[p]=w;heights[p]=h;resetFlow();}
    public synchronized void clear(){templates[0]=templates[1]=null;learning=-1;resetFlow();}
    public synchronized void resetFlow(){candidate=-1;streak=0;last=-1;lastSwitch=-1;count=0;learning=-1;}
    public synchronized void learn(int p){if(p<0||p>1)throw new IllegalArgumentException("profile");learning=p;count=0;last=-1;java.util.Arrays.fill(sum,0);}
    public synchronized boolean learning(){return learning>=0;}
    public synchronized int[] template(int p){return templates[p]==null?null:templates[p].clone();}
    public synchronized int width(int p){return widths[p];}public synchronized int height(int p){return heights[p];}
    private static boolean valid(int[] rows){if(rows==null||rows.length!=ROWS)return false;for(int v:rows)if(v<0||v>1000)return false;return true;}
    private int features(){if(templates[0]==null||templates[1]==null||widths[0]!=widths[1]||heights[0]!=heights[1])return 0;int n=0;for(int y=0;y<ROWS;y++)if(edge(y)&&different(y))n++;return n;}
    private static boolean edge(int y){return y<16||y>=48;}
    private boolean different(int y){int a=templates[0][y],b=templates[1][y];return Math.max(a,b)>=850&&Math.min(a,b)<=350;}
    public synchronized boolean ready(){return features()>=4;}
    public synchronized int classify(int[] rows,int w,int h){
        if(!valid(rows)||!ready()||w!=widths[0]||h!=heights[0])return -1;
        int dark=0;for(int v:rows)if(v>=850)dark++;if(dark>52)return -1; // near-black scenes are ambiguous
        int[] error=new int[2];int n=0;for(int y=0;y<ROWS;y++)if(edge(y)&&different(y)){n++;for(int p=0;p<2;p++)error[p]+=Math.abs(rows[y]-templates[p][y]);}
        int best=error[0]<=error[1]?0:1;return error[best]/n<=100&&(error[1-best]-error[best])/n>=300?best:-1;
    }
    /** Learning completion is encoded as 10/11; a stable profile change as 0/1; calibration dimension failure as 12; otherwise -1. */
    public synchronized int accept(int[] rows,int w,int h,long now,int current,boolean enabled){
        if(!valid(rows))return -1;if(last>=0&&now-last<200)return -1;
        if(last>=0&&now-last>600){candidate=-1;streak=0;if(learning>=0){count=0;java.util.Arrays.fill(sum,0);}}
        last=now;
        if(learning>=0){if(count==0){learnW=w;learnH=h;}if(w!=learnW||h!=learnH){learning=-1;return 12;}for(int y=0;y<ROWS;y++)sum[y]+=rows[y];if(++count<SAMPLES)return -1;int p=learning;int[] model=new int[ROWS];for(int y=0;y<ROWS;y++)model[y]=sum[y]/SAMPLES;templates[p]=model;widths[p]=w;heights[p]=h;learning=-1;candidate=-1;streak=0;return 10+p;}
        if(!enabled){candidate=-1;streak=0;return -1;}
        int next=classify(rows,w,h);if(next<0||next==current){candidate=-1;streak=0;return -1;}
        if(candidate!=next){candidate=next;streak=1;}else streak++;
        if(streak>=6&&(lastSwitch<0||now-lastSwitch>=2000)){candidate=-1;streak=0;lastSwitch=now;return next;}return -1;
    }
    public static int[] signature(int[] rgb){if(rgb.length!=4096)throw new IllegalArgumentException("64x64 signature");int[] rows=new int[ROWS];for(int y=0;y<64;y++){int dark=0;for(int x=4;x<60;x++){int c=rgb[y*64+x],l=(77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255)+128)>>8;if(l<24)dark++;}rows[y]=dark*1000/56;}return rows;}
}
