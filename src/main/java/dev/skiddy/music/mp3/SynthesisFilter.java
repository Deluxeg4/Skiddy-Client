package dev.skiddy.music.mp3;

import java.io.IOException;

public class SynthesisFilter {
   private float[] v1;
   private float[] v2;
   private float[] actual_v;
   private int actual_write_pos;
   private float[] samples;
   private int channel;
   private float scalefactor;
   private float[] eq;
   private float[] _tmpOut = new float[32];
   private static final float cos1_64 = (float)(1.0 / (2.0 * Math.cos(0.04908738521234052)));
   private static final float cos3_64 = (float)(1.0 / (2.0 * Math.cos(0.14726215563702155)));
   private static final float cos5_64 = (float)(1.0 / (2.0 * Math.cos(0.2454369260617026)));
   private static final float cos7_64 = (float)(1.0 / (2.0 * Math.cos(0.3436116964863836)));
   private static final float cos9_64 = (float)(1.0 / (2.0 * Math.cos(0.44178646691106466)));
   private static final float cos11_64 = (float)(1.0 / (2.0 * Math.cos(0.5399612373357456)));
   private static final float cos13_64 = (float)(1.0 / (2.0 * Math.cos(0.6381360077604268)));
   private static final float cos15_64 = (float)(1.0 / (2.0 * Math.cos(0.7363107781851077)));
   private static final float cos17_64 = (float)(1.0 / (2.0 * Math.cos(0.8344855486097889)));
   private static final float cos19_64 = (float)(1.0 / (2.0 * Math.cos(0.9326603190344698)));
   private static final float cos21_64 = (float)(1.0 / (2.0 * Math.cos(1.030835089459151)));
   private static final float cos23_64 = (float)(1.0 / (2.0 * Math.cos(1.1290098598838318)));
   private static final float cos25_64 = (float)(1.0 / (2.0 * Math.cos(1.227184630308513)));
   private static final float cos27_64 = (float)(1.0 / (2.0 * Math.cos(1.325359400733194)));
   private static final float cos29_64 = (float)(1.0 / (2.0 * Math.cos(1.423534171157875)));
   private static final float cos31_64 = (float)(1.0 / (2.0 * Math.cos(1.521708941582556)));
   private static final float cos1_32 = (float)(1.0 / (2.0 * Math.cos(0.09817477042468103)));
   private static final float cos3_32 = (float)(1.0 / (2.0 * Math.cos(0.2945243112740431)));
   private static final float cos5_32 = (float)(1.0 / (2.0 * Math.cos(0.4908738521234052)));
   private static final float cos7_32 = (float)(1.0 / (2.0 * Math.cos(0.6872233929727672)));
   private static final float cos9_32 = (float)(1.0 / (2.0 * Math.cos(0.8835729338221293)));
   private static final float cos11_32 = (float)(1.0 / (2.0 * Math.cos(1.0799224746714913)));
   private static final float cos13_32 = (float)(1.0 / (2.0 * Math.cos(1.2762720155208536)));
   private static final float cos15_32 = (float)(1.0 / (2.0 * Math.cos(1.4726215563702154)));
   private static final float cos1_16 = (float)(1.0 / (2.0 * Math.cos(Math.PI / 16)));
   private static final float cos3_16 = (float)(1.0 / (2.0 * Math.cos(0.5890486225480862)));
   private static final float cos5_16 = (float)(1.0 / (2.0 * Math.cos(0.9817477042468103)));
   private static final float cos7_16 = (float)(1.0 / (2.0 * Math.cos(1.3744467859455345)));
   private static final float cos1_8 = (float)(1.0 / (2.0 * Math.cos(Math.PI / 8)));
   private static final float cos3_8 = (float)(1.0 / (2.0 * Math.cos(Math.PI * 3.0 / 8.0)));
   private static final float cos1_4 = (float)(1.0 / (2.0 * Math.cos(Math.PI / 4)));
   private static float[] d = null;
   private static float[][] subbandCoefficients = null;

   public SynthesisFilter(int channel, float scalefactor, float[] eq0) {
      if (d == null) {
         d = load_d();
         subbandCoefficients = splitArray(d);
      }

      this.v1 = new float[512];
      this.v2 = new float[512];
      this.samples = new float[32];
      this.channel = channel;
      this.scalefactor = scalefactor;
      this.setEQ(this.eq);
      this.reset();
   }

   public void setEQ(float[] eq) {
      this.eq = eq;
      if (this.eq == null) {
         this.eq = new float[32];

         for (int i = 0; i < 32; i++) {
            this.eq[i] = 1.0F;
         }
      }

      if (this.eq.length < 32) {
         throw new IllegalArgumentException("eq0");
      }
   }

   public void reset() {
      for (int i = 0; i < 512; i++) {
         this.v2[i] = 0.0F;
         this.v1[i] = 0.0F;
      }

      for (int i = 0; i < 32; i++) {
         this.samples[i] = 0.0F;
      }

      this.actual_v = this.v1;
      this.actual_write_pos = 15;
   }

   public void input_sample(float sample, int subbandnumber) {
      this.samples[subbandnumber] = this.eq[subbandnumber] * sample;
   }

   public void input_samples(float[] newSamples) {
      for (int i = 31; i >= 0; i--) {
         this.samples[i] = newSamples[i] * this.eq[i];
      }
   }

   private void compute_new_v() {
      float[] s = this.samples;
      float s0 = s[0];
      float s1 = s[1];
      float s2 = s[2];
      float s3 = s[3];
      float s4 = s[4];
      float s5 = s[5];
      float s6 = s[6];
      float s7 = s[7];
      float s8 = s[8];
      float s9 = s[9];
      float s10 = s[10];
      float s11 = s[11];
      float s12 = s[12];
      float s13 = s[13];
      float s14 = s[14];
      float s15 = s[15];
      float s16 = s[16];
      float s17 = s[17];
      float s18 = s[18];
      float s19 = s[19];
      float s20 = s[20];
      float s21 = s[21];
      float s22 = s[22];
      float s23 = s[23];
      float s24 = s[24];
      float s25 = s[25];
      float s26 = s[26];
      float s27 = s[27];
      float s28 = s[28];
      float s29 = s[29];
      float s30 = s[30];
      float s31 = s[31];
      float t1 = s0 + s31;
      float t2 = s1 + s30;
      float t3 = s2 + s29;
      float t4 = s3 + s28;
      float t5 = s4 + s27;
      float t6 = s5 + s26;
      float t7 = s6 + s25;
      float t8 = s7 + s24;
      float t9 = s8 + s23;
      float t10 = s9 + s22;
      float t11 = s10 + s21;
      float t12 = s11 + s20;
      float t13 = s12 + s19;
      float t14 = s13 + s18;
      float t15 = s14 + s17;
      float t16 = s15 + s16;
      float t17 = t1 + t16;
      float t18 = t2 + t15;
      float t19 = t3 + t14;
      float t20 = t4 + t13;
      float t21 = t5 + t12;
      float t22 = t6 + t11;
      float t23 = t7 + t10;
      float t24 = t8 + t9;
      float t25 = (t1 - t16) * cos1_32;
      float t26 = (t2 - t15) * cos3_32;
      float t27 = (t3 - t14) * cos5_32;
      float t28 = (t4 - t13) * cos7_32;
      float t29 = (t5 - t12) * cos9_32;
      float t30 = (t6 - t11) * cos11_32;
      float t31 = (t7 - t10) * cos13_32;
      float t32 = (t8 - t9) * cos15_32;
      float t33 = t17 + t24;
      float t34 = t18 + t23;
      float t35 = t19 + t22;
      float t36 = t20 + t21;
      float t37 = (t17 - t24) * cos1_16;
      float t38 = (t18 - t23) * cos3_16;
      float t39 = (t19 - t22) * cos5_16;
      float t40 = (t20 - t21) * cos7_16;
      float t41 = t25 + t32;
      float t42 = t26 + t31;
      float t43 = t27 + t30;
      float t44 = t28 + t29;
      float t45 = (t25 - t32) * cos1_16;
      float t46 = (t26 - t31) * cos3_16;
      float t47 = (t27 - t30) * cos5_16;
      float t48 = (t28 - t29) * cos7_16;
      float t49 = t33 + t36;
      float t50 = t34 + t35;
      float t51 = (t33 - t36) * cos1_8;
      float t52 = (t34 - t35) * cos3_8;
      float t53 = t37 + t40;
      float t54 = t38 + t39;
      float t55 = (t37 - t40) * cos1_8;
      float t56 = (t38 - t39) * cos3_8;
      float t57 = t41 + t44;
      float t58 = t42 + t43;
      float t59 = (t41 - t44) * cos1_8;
      float t60 = (t42 - t43) * cos3_8;
      float t61 = t45 + t48;
      float t62 = t46 + t47;
      float t63 = (t45 - t48) * cos1_8;
      float t64 = (t46 - t47) * cos3_8;
      float t65 = t49 + t50;
      float t66 = (t49 - t50) * cos1_4;
      float t67 = t51 + t52;
      float t68 = (t51 - t52) * cos1_4;
      float t69 = t53 + t54;
      float t70 = (t53 - t54) * cos1_4;
      float t71 = t55 + t56;
      float t72 = (t55 - t56) * cos1_4;
      float t73 = t57 + t58;
      float t74 = (t57 - t58) * cos1_4;
      float t75 = t59 + t60;
      float t76 = (t59 - t60) * cos1_4;
      float t77 = t61 + t62;
      float t78 = (t61 - t62) * cos1_4;
      float t79 = t63 + t64;
      float t80 = (t63 - t64) * cos1_4;
      float t81 = t72 + t70;
      float t82 = -t81 - t71;
      float t83 = -t71 - t72 - t69;
      float t84 = t80 + t76;
      float t85 = t84 + t78;
      float t86 = t80 + t78 + t74;
      float t87 = -t86 - t79;
      float t88 = -t79 - t80 - t75 - t76;
      float t89 = t88 - t78;
      float t90 = -t79 - t80 - t77 - t73;
      float t91 = t88 - t77;
      float t92 = -t65;
      float t93 = -t68 - t67;
      float t94 = (s0 - s31) * cos1_64;
      float t95 = (s1 - s30) * cos3_64;
      float t96 = (s2 - s29) * cos5_64;
      float t97 = (s3 - s28) * cos7_64;
      float t98 = (s4 - s27) * cos9_64;
      float t99 = (s5 - s26) * cos11_64;
      float t100 = (s6 - s25) * cos13_64;
      float t101 = (s7 - s24) * cos15_64;
      float t102 = (s8 - s23) * cos17_64;
      float t103 = (s9 - s22) * cos19_64;
      float t104 = (s10 - s21) * cos21_64;
      float t105 = (s11 - s20) * cos23_64;
      float t106 = (s12 - s19) * cos25_64;
      float t107 = (s13 - s18) * cos27_64;
      float t108 = (s14 - s17) * cos29_64;
      float t109 = (s15 - s16) * cos31_64;
      float t110 = t94 + t109;
      float t111 = t95 + t108;
      float t112 = t96 + t107;
      float t113 = t97 + t106;
      float t114 = t98 + t105;
      float t115 = t99 + t104;
      float t116 = t100 + t103;
      float t117 = t101 + t102;
      float t118 = (t94 - t109) * cos1_32;
      float t119 = (t95 - t108) * cos3_32;
      float t120 = (t96 - t107) * cos5_32;
      float t121 = (t97 - t106) * cos7_32;
      float t122 = (t98 - t105) * cos9_32;
      float t123 = (t99 - t104) * cos11_32;
      float t124 = (t100 - t103) * cos13_32;
      float t125 = (t101 - t102) * cos15_32;
      float t126 = t110 + t117;
      float t127 = t111 + t116;
      float t128 = t112 + t115;
      float t129 = t113 + t114;
      float t130 = (t110 - t117) * cos1_16;
      float t131 = (t111 - t116) * cos3_16;
      float t132 = (t112 - t115) * cos5_16;
      float t133 = (t113 - t114) * cos7_16;
      float t134 = t118 + t125;
      float t135 = t119 + t124;
      float t136 = t120 + t123;
      float t137 = t121 + t122;
      float t138 = (t118 - t125) * cos1_16;
      float t139 = (t119 - t124) * cos3_16;
      float t140 = (t120 - t123) * cos5_16;
      float t141 = (t121 - t122) * cos7_16;
      float t142 = t126 + t129;
      float t143 = t127 + t128;
      float t144 = (t126 - t129) * cos1_8;
      float t145 = (t127 - t128) * cos3_8;
      float t146 = t130 + t133;
      float t147 = t131 + t132;
      float t148 = (t130 - t133) * cos1_8;
      float t149 = (t131 - t132) * cos3_8;
      float t150 = t134 + t137;
      float t151 = t135 + t136;
      float t152 = (t134 - t137) * cos1_8;
      float t153 = (t135 - t136) * cos3_8;
      float t154 = t138 + t141;
      float t155 = t139 + t140;
      float t156 = (t138 - t141) * cos1_8;
      float t157 = (t139 - t140) * cos3_8;
      float t158 = t142 + t143;
      float t159 = (t142 - t143) * cos1_4;
      float t160 = t144 + t145;
      float t161 = (t144 - t145) * cos1_4;
      float t162 = t146 + t147;
      float t163 = (t146 - t147) * cos1_4;
      float t164 = t148 + t149;
      float t165 = (t148 - t149) * cos1_4;
      float t166 = t150 + t151;
      float t167 = (t150 - t151) * cos1_4;
      float t168 = t152 + t153;
      float t169 = (t152 - t153) * cos1_4;
      float t170 = t154 + t155;
      float t171 = (t154 - t155) * cos1_4;
      float t172 = t156 + t157;
      float t0;
      float t173 = t0 = (t156 - t157) * cos1_4;
      float t174 = t173 + t165;
      float t175 = t174 + t169;
      float t176 = t175 + t163 + t171;
      float t177 = t0 + t169 + t161;
      float t178 = t177 + t171;
      float t179 = t171 + t0 + t167;
      float t180 = t179 + t159;
      float t181 = -t180 - t172;
      float t182 = t179 + t163 + t165;
      float t183 = -t182 - t164 - t172;
      float t184 = -t168 - t169 - t172 - t0;
      float t185 = t184 - t171 - t160 - t161;
      float t186 = t184 - t171 - t163 - t164 - t165;
      float t187 = t184 - t170 - t160 - t161;
      float t188 = t162 + t164 + t165;
      float t189 = t184 - t170 - t188;
      float t190 = -t166 - t170 - t172 - t0;
      float t191 = t190 - t158;
      float t192 = t190 - t188;
      float[] dest = this.actual_v;
      int pos = this.actual_write_pos;
      dest[0 + pos] = t66;
      dest[16 + pos] = t180;
      dest[32 + pos] = t86;
      dest[48 + pos] = t182;
      dest[64 + pos] = t81;
      dest[80 + pos] = t176;
      dest[96 + pos] = t85;
      dest[112 + pos] = t178;
      dest[128 + pos] = t68;
      dest[144 + pos] = t177;
      dest[160 + pos] = t84;
      dest[176 + pos] = t175;
      dest[192 + pos] = t72;
      dest[208 + pos] = t174;
      dest[224 + pos] = t80;
      dest[240 + pos] = t173;
      dest[256 + pos] = 0.0F;
      dest[272 + pos] = -t173;
      dest[288 + pos] = -t80;
      dest[304 + pos] = -t174;
      dest[320 + pos] = -t72;
      dest[336 + pos] = -t175;
      dest[352 + pos] = -t84;
      dest[368 + pos] = -t177;
      dest[384 + pos] = -t68;
      dest[400 + pos] = -t178;
      dest[416 + pos] = -t85;
      dest[432 + pos] = -t176;
      dest[448 + pos] = -t81;
      dest[464 + pos] = -t182;
      dest[480 + pos] = -t86;
      dest[496 + pos] = -t180;
      float[] otherDest = this.actual_v == this.v1 ? this.v2 : this.v1;
      otherDest[0 + pos] = -t66;
      otherDest[16 + pos] = t181;
      otherDest[32 + pos] = t87;
      otherDest[48 + pos] = t183;
      otherDest[64 + pos] = t82;
      otherDest[80 + pos] = t186;
      otherDest[96 + pos] = t89;
      otherDest[112 + pos] = t185;
      otherDest[128 + pos] = t93;
      otherDest[144 + pos] = t187;
      otherDest[160 + pos] = t91;
      otherDest[176 + pos] = t189;
      otherDest[192 + pos] = t83;
      otherDest[208 + pos] = t192;
      otherDest[224 + pos] = t90;
      otherDest[240 + pos] = t191;
      otherDest[256 + pos] = t92;
      otherDest[272 + pos] = t191;
      otherDest[288 + pos] = t90;
      otherDest[304 + pos] = t192;
      otherDest[320 + pos] = t83;
      otherDest[336 + pos] = t189;
      otherDest[352 + pos] = t91;
      otherDest[368 + pos] = t187;
      otherDest[384 + pos] = t93;
      otherDest[400 + pos] = t185;
      otherDest[416 + pos] = t89;
      otherDest[432 + pos] = t186;
      otherDest[448 + pos] = t82;
      otherDest[464 + pos] = t183;
      otherDest[480 + pos] = t87;
      otherDest[496 + pos] = t181;
   }

   private void compute_pcm_samples0(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[0 + dvp] * dp[0]
                  + vp[15 + dvp] * dp[1]
                  + vp[14 + dvp] * dp[2]
                  + vp[13 + dvp] * dp[3]
                  + vp[12 + dvp] * dp[4]
                  + vp[11 + dvp] * dp[5]
                  + vp[10 + dvp] * dp[6]
                  + vp[9 + dvp] * dp[7]
                  + vp[8 + dvp] * dp[8]
                  + vp[7 + dvp] * dp[9]
                  + vp[6 + dvp] * dp[10]
                  + vp[5 + dvp] * dp[11]
                  + vp[4 + dvp] * dp[12]
                  + vp[3 + dvp] * dp[13]
                  + vp[2 + dvp] * dp[14]
                  + vp[1 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples1(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[1 + dvp] * dp[0]
                  + vp[0 + dvp] * dp[1]
                  + vp[15 + dvp] * dp[2]
                  + vp[14 + dvp] * dp[3]
                  + vp[13 + dvp] * dp[4]
                  + vp[12 + dvp] * dp[5]
                  + vp[11 + dvp] * dp[6]
                  + vp[10 + dvp] * dp[7]
                  + vp[9 + dvp] * dp[8]
                  + vp[8 + dvp] * dp[9]
                  + vp[7 + dvp] * dp[10]
                  + vp[6 + dvp] * dp[11]
                  + vp[5 + dvp] * dp[12]
                  + vp[4 + dvp] * dp[13]
                  + vp[3 + dvp] * dp[14]
                  + vp[2 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples2(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[2 + dvp] * dp[0]
                  + vp[1 + dvp] * dp[1]
                  + vp[0 + dvp] * dp[2]
                  + vp[15 + dvp] * dp[3]
                  + vp[14 + dvp] * dp[4]
                  + vp[13 + dvp] * dp[5]
                  + vp[12 + dvp] * dp[6]
                  + vp[11 + dvp] * dp[7]
                  + vp[10 + dvp] * dp[8]
                  + vp[9 + dvp] * dp[9]
                  + vp[8 + dvp] * dp[10]
                  + vp[7 + dvp] * dp[11]
                  + vp[6 + dvp] * dp[12]
                  + vp[5 + dvp] * dp[13]
                  + vp[4 + dvp] * dp[14]
                  + vp[3 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples3(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[3 + dvp] * dp[0]
                  + vp[2 + dvp] * dp[1]
                  + vp[1 + dvp] * dp[2]
                  + vp[0 + dvp] * dp[3]
                  + vp[15 + dvp] * dp[4]
                  + vp[14 + dvp] * dp[5]
                  + vp[13 + dvp] * dp[6]
                  + vp[12 + dvp] * dp[7]
                  + vp[11 + dvp] * dp[8]
                  + vp[10 + dvp] * dp[9]
                  + vp[9 + dvp] * dp[10]
                  + vp[8 + dvp] * dp[11]
                  + vp[7 + dvp] * dp[12]
                  + vp[6 + dvp] * dp[13]
                  + vp[5 + dvp] * dp[14]
                  + vp[4 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples4(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[4 + dvp] * dp[0]
                  + vp[3 + dvp] * dp[1]
                  + vp[2 + dvp] * dp[2]
                  + vp[1 + dvp] * dp[3]
                  + vp[0 + dvp] * dp[4]
                  + vp[15 + dvp] * dp[5]
                  + vp[14 + dvp] * dp[6]
                  + vp[13 + dvp] * dp[7]
                  + vp[12 + dvp] * dp[8]
                  + vp[11 + dvp] * dp[9]
                  + vp[10 + dvp] * dp[10]
                  + vp[9 + dvp] * dp[11]
                  + vp[8 + dvp] * dp[12]
                  + vp[7 + dvp] * dp[13]
                  + vp[6 + dvp] * dp[14]
                  + vp[5 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples5(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[5 + dvp] * dp[0]
                  + vp[4 + dvp] * dp[1]
                  + vp[3 + dvp] * dp[2]
                  + vp[2 + dvp] * dp[3]
                  + vp[1 + dvp] * dp[4]
                  + vp[0 + dvp] * dp[5]
                  + vp[15 + dvp] * dp[6]
                  + vp[14 + dvp] * dp[7]
                  + vp[13 + dvp] * dp[8]
                  + vp[12 + dvp] * dp[9]
                  + vp[11 + dvp] * dp[10]
                  + vp[10 + dvp] * dp[11]
                  + vp[9 + dvp] * dp[12]
                  + vp[8 + dvp] * dp[13]
                  + vp[7 + dvp] * dp[14]
                  + vp[6 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples6(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[6 + dvp] * dp[0]
                  + vp[5 + dvp] * dp[1]
                  + vp[4 + dvp] * dp[2]
                  + vp[3 + dvp] * dp[3]
                  + vp[2 + dvp] * dp[4]
                  + vp[1 + dvp] * dp[5]
                  + vp[0 + dvp] * dp[6]
                  + vp[15 + dvp] * dp[7]
                  + vp[14 + dvp] * dp[8]
                  + vp[13 + dvp] * dp[9]
                  + vp[12 + dvp] * dp[10]
                  + vp[11 + dvp] * dp[11]
                  + vp[10 + dvp] * dp[12]
                  + vp[9 + dvp] * dp[13]
                  + vp[8 + dvp] * dp[14]
                  + vp[7 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples7(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[7 + dvp] * dp[0]
                  + vp[6 + dvp] * dp[1]
                  + vp[5 + dvp] * dp[2]
                  + vp[4 + dvp] * dp[3]
                  + vp[3 + dvp] * dp[4]
                  + vp[2 + dvp] * dp[5]
                  + vp[1 + dvp] * dp[6]
                  + vp[0 + dvp] * dp[7]
                  + vp[15 + dvp] * dp[8]
                  + vp[14 + dvp] * dp[9]
                  + vp[13 + dvp] * dp[10]
                  + vp[12 + dvp] * dp[11]
                  + vp[11 + dvp] * dp[12]
                  + vp[10 + dvp] * dp[13]
                  + vp[9 + dvp] * dp[14]
                  + vp[8 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples8(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[8 + dvp] * dp[0]
                  + vp[7 + dvp] * dp[1]
                  + vp[6 + dvp] * dp[2]
                  + vp[5 + dvp] * dp[3]
                  + vp[4 + dvp] * dp[4]
                  + vp[3 + dvp] * dp[5]
                  + vp[2 + dvp] * dp[6]
                  + vp[1 + dvp] * dp[7]
                  + vp[0 + dvp] * dp[8]
                  + vp[15 + dvp] * dp[9]
                  + vp[14 + dvp] * dp[10]
                  + vp[13 + dvp] * dp[11]
                  + vp[12 + dvp] * dp[12]
                  + vp[11 + dvp] * dp[13]
                  + vp[10 + dvp] * dp[14]
                  + vp[9 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples9(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[9 + dvp] * dp[0]
                  + vp[8 + dvp] * dp[1]
                  + vp[7 + dvp] * dp[2]
                  + vp[6 + dvp] * dp[3]
                  + vp[5 + dvp] * dp[4]
                  + vp[4 + dvp] * dp[5]
                  + vp[3 + dvp] * dp[6]
                  + vp[2 + dvp] * dp[7]
                  + vp[1 + dvp] * dp[8]
                  + vp[0 + dvp] * dp[9]
                  + vp[15 + dvp] * dp[10]
                  + vp[14 + dvp] * dp[11]
                  + vp[13 + dvp] * dp[12]
                  + vp[12 + dvp] * dp[13]
                  + vp[11 + dvp] * dp[14]
                  + vp[10 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples10(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[10 + dvp] * dp[0]
                  + vp[9 + dvp] * dp[1]
                  + vp[8 + dvp] * dp[2]
                  + vp[7 + dvp] * dp[3]
                  + vp[6 + dvp] * dp[4]
                  + vp[5 + dvp] * dp[5]
                  + vp[4 + dvp] * dp[6]
                  + vp[3 + dvp] * dp[7]
                  + vp[2 + dvp] * dp[8]
                  + vp[1 + dvp] * dp[9]
                  + vp[0 + dvp] * dp[10]
                  + vp[15 + dvp] * dp[11]
                  + vp[14 + dvp] * dp[12]
                  + vp[13 + dvp] * dp[13]
                  + vp[12 + dvp] * dp[14]
                  + vp[11 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples11(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[11 + dvp] * dp[0]
                  + vp[10 + dvp] * dp[1]
                  + vp[9 + dvp] * dp[2]
                  + vp[8 + dvp] * dp[3]
                  + vp[7 + dvp] * dp[4]
                  + vp[6 + dvp] * dp[5]
                  + vp[5 + dvp] * dp[6]
                  + vp[4 + dvp] * dp[7]
                  + vp[3 + dvp] * dp[8]
                  + vp[2 + dvp] * dp[9]
                  + vp[1 + dvp] * dp[10]
                  + vp[0 + dvp] * dp[11]
                  + vp[15 + dvp] * dp[12]
                  + vp[14 + dvp] * dp[13]
                  + vp[13 + dvp] * dp[14]
                  + vp[12 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples12(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[12 + dvp] * dp[0]
                  + vp[11 + dvp] * dp[1]
                  + vp[10 + dvp] * dp[2]
                  + vp[9 + dvp] * dp[3]
                  + vp[8 + dvp] * dp[4]
                  + vp[7 + dvp] * dp[5]
                  + vp[6 + dvp] * dp[6]
                  + vp[5 + dvp] * dp[7]
                  + vp[4 + dvp] * dp[8]
                  + vp[3 + dvp] * dp[9]
                  + vp[2 + dvp] * dp[10]
                  + vp[1 + dvp] * dp[11]
                  + vp[0 + dvp] * dp[12]
                  + vp[15 + dvp] * dp[13]
                  + vp[14 + dvp] * dp[14]
                  + vp[13 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples13(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[13 + dvp] * dp[0]
                  + vp[12 + dvp] * dp[1]
                  + vp[11 + dvp] * dp[2]
                  + vp[10 + dvp] * dp[3]
                  + vp[9 + dvp] * dp[4]
                  + vp[8 + dvp] * dp[5]
                  + vp[7 + dvp] * dp[6]
                  + vp[6 + dvp] * dp[7]
                  + vp[5 + dvp] * dp[8]
                  + vp[4 + dvp] * dp[9]
                  + vp[3 + dvp] * dp[10]
                  + vp[2 + dvp] * dp[11]
                  + vp[1 + dvp] * dp[12]
                  + vp[0 + dvp] * dp[13]
                  + vp[15 + dvp] * dp[14]
                  + vp[14 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples14(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[14 + dvp] * dp[0]
                  + vp[13 + dvp] * dp[1]
                  + vp[12 + dvp] * dp[2]
                  + vp[11 + dvp] * dp[3]
                  + vp[10 + dvp] * dp[4]
                  + vp[9 + dvp] * dp[5]
                  + vp[8 + dvp] * dp[6]
                  + vp[7 + dvp] * dp[7]
                  + vp[6 + dvp] * dp[8]
                  + vp[5 + dvp] * dp[9]
                  + vp[4 + dvp] * dp[10]
                  + vp[3 + dvp] * dp[11]
                  + vp[2 + dvp] * dp[12]
                  + vp[1 + dvp] * dp[13]
                  + vp[0 + dvp] * dp[14]
                  + vp[15 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples15(Obuffer obuffer) {
      float[] vp = this.actual_v;
      float[] tmpOut = this._tmpOut;
      int dvp = 0;

      for (int i = 0; i < 32; i++) {
         float[] dp = subbandCoefficients[i];
         tmpOut[i] = (
               vp[15 + dvp] * dp[0]
                  + vp[14 + dvp] * dp[1]
                  + vp[13 + dvp] * dp[2]
                  + vp[12 + dvp] * dp[3]
                  + vp[11 + dvp] * dp[4]
                  + vp[10 + dvp] * dp[5]
                  + vp[9 + dvp] * dp[6]
                  + vp[8 + dvp] * dp[7]
                  + vp[7 + dvp] * dp[8]
                  + vp[6 + dvp] * dp[9]
                  + vp[5 + dvp] * dp[10]
                  + vp[4 + dvp] * dp[11]
                  + vp[3 + dvp] * dp[12]
                  + vp[2 + dvp] * dp[13]
                  + vp[1 + dvp] * dp[14]
                  + vp[0 + dvp] * dp[15]
            )
            * this.scalefactor;
         dvp += 16;
      }
   }

   private void compute_pcm_samples(Obuffer obuffer) {
      switch (this.actual_write_pos) {
         case 0:
            this.compute_pcm_samples0(obuffer);
            break;
         case 1:
            this.compute_pcm_samples1(obuffer);
            break;
         case 2:
            this.compute_pcm_samples2(obuffer);
            break;
         case 3:
            this.compute_pcm_samples3(obuffer);
            break;
         case 4:
            this.compute_pcm_samples4(obuffer);
            break;
         case 5:
            this.compute_pcm_samples5(obuffer);
            break;
         case 6:
            this.compute_pcm_samples6(obuffer);
            break;
         case 7:
            this.compute_pcm_samples7(obuffer);
            break;
         case 8:
            this.compute_pcm_samples8(obuffer);
            break;
         case 9:
            this.compute_pcm_samples9(obuffer);
            break;
         case 10:
            this.compute_pcm_samples10(obuffer);
            break;
         case 11:
            this.compute_pcm_samples11(obuffer);
            break;
         case 12:
            this.compute_pcm_samples12(obuffer);
            break;
         case 13:
            this.compute_pcm_samples13(obuffer);
            break;
         case 14:
            this.compute_pcm_samples14(obuffer);
            break;
         case 15:
            this.compute_pcm_samples15(obuffer);
      }

      if (obuffer != null) {
         obuffer.appendSamples(this.channel, this._tmpOut);
      }
   }

   public void calculate_pcm_samples(Obuffer obuffer) {
      this.compute_new_v();
      this.compute_pcm_samples(obuffer);
      this.actual_write_pos = this.actual_write_pos + 1 & 15;
      this.actual_v = this.actual_v == this.v1 ? this.v2 : this.v1;

      for (int i = 0; i < 32; i++) {
         this.samples[i] = 0.0F;
      }
   }

   private static float[] load_d() {
      try {
         return (float[])JavaLayerUtils.deserializeArrayResource("sfd.ser", float.class);
      } catch (IOException ex) {
         throw new ExceptionInInitializerError(ex);
      }
   }

   private static float[][] splitArray(float[] array) {
      int blockSize = 16;
      int size = array.length / blockSize;
      float[][] split = new float[size][];

      for (int i = 0; i < size; i++) {
         split[i] = subArray(array, i * blockSize);
      }

      return split;
   }

   private static float[] subArray(float[] array, int offs) {
      int len = 16;
      if (offs + len > array.length) {
         len = array.length - offs;
      }

      if (len < 0) {
         len = 0;
      }

      float[] subarray = new float[len];

      for (int i = 0; i < len; i++) {
         subarray[i] = array[offs + i];
      }

      return subarray;
   }
}
