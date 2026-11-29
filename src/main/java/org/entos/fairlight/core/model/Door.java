package org.entos.fairlight.core.model;

/** Det som gör en låda till en dörr, ett galler eller en lucka. */
public final class Door {
    public boolean open;
    /** Sant om dörren kräver nyckel. Nyckelns fält opens ska då bära dörrens namn. */
    public boolean locked;
    /**
     * Regel på ena sidan: dörren kan bara öppnas av någon som står på den sidan.
     * +1 betyder sidan med högre koordinat tvärs väggen, -1 den lägre, 0 ingen regel.
     */
    public int boltSide;
    /** Sant om dörren bara styrs av en mekanism och inte kan öppnas för hand. */
    public boolean mechanical;
    /** Sant om dörren går att se igenom när den är stängd (galler). */
    public boolean grille;
    /** Sant om dörren ligger i golvet (lucka). */
    public boolean hatch;

    public Door() { }
}
