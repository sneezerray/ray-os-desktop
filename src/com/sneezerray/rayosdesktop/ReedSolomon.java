package com.sneezerray.rayosdesktop;
public final class ReedSolomon {
    static byte[] computeDivisor(int degree){ byte[] r=new byte[degree+1]; r[r.length-1]=(byte)1; int root=1; for(int i=0;i<degree;i++){ byte[] r2=new byte[r.length]; for(int j=0;j<r.length-1;j++){ r2[j]=(byte)(multiply(r[j]&0xFF,root)^multiply(r[j+1]&0xFF,1)); } r2[r.length-1]=(byte)multiply(r[r.length-1]&0xFF,root); r=r2; root=multiply(root,0x02);} return r; }
    static byte[] computeRemainder(byte[] data, byte[] divisor){ byte[] result=new byte[divisor.length-1]; for(byte b:data){ int factor = (b^ (result.length>0?result[0]:0))&0xFF; System.arraycopy(result,1,result,0,result.length-1); result[result.length-1]=0; for(int i=0;i<divisor.length-1;i++) result[i]^=(byte)multiply(divisor[i+1]&0xFF,factor); } return result; }
    static int multiply(int x,int y){ int z=0; for(int i=7;i>=0;i--) { z=(z<<1)^((z>>>7)*0x11D); z^=((y>>>i)&1)*x; } return z&0xFF; }
}
