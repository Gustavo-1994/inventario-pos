package co.portafolio.inventario.integracion;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class RelojMutable extends Clock {

    private final ZoneId zona;
    private Instant actual;

    public RelojMutable(LocalDateTime inicio, ZoneId zona) {
        this.zona = zona;
        this.actual = inicio.atZone(zona).toInstant();
    }

    public void fijar(LocalDateTime momento) {
        this.actual = momento.atZone(zona).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId otra) {
        return Clock.fixed(actual, otra);
    }

    @Override
    public Instant instant() {
        return actual;
    }
}
