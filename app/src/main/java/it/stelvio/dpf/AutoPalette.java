package it.stelvio.dpf;

final class AutoPalette {
    final int accent, border, idle, fill;
    AutoPalette(boolean standard,int night){
        accent=standard?0xfff3384e:night;
        border=standard?0xffc42c40:shade(night,82);
        idle=standard?0xffa52b3c:shade(night,70);
        fill=standard?0xff741c29:shade(night,43);
    }
    private static int shade(int rgb,int percent){
        int result=0xff000000;
        for(int shift=0;shift<=16;shift+=8)
            result|=(((rgb>>>shift)&255)*percent/100)<<shift;
        return result;
    }
}
