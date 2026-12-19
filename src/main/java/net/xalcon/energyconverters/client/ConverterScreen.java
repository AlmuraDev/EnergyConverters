package net.xalcon.energyconverters.client;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.xalcon.energyconverters.common.network.BridgeStats;
import net.xalcon.energyconverters.common.network.ConverterStats;
import net.xalcon.energyconverters.common.network.ModNetwork;
import org.inspirenxe.strata.api.ComponentFactory;
import org.inspirenxe.strata.api.component.Component;
import org.inspirenxe.strata.api.control.button.Button;
import org.inspirenxe.strata.api.control.display.Label;
import org.inspirenxe.strata.api.control.display.ProgressBar;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.event.Subscription;
import org.inspirenxe.strata.api.layout.Anchor;
import org.inspirenxe.strata.api.layout.HorizontalAlignment;
import org.inspirenxe.strata.api.layout.StackPanel;
import org.inspirenxe.strata.api.layout.VerticalAlignment;
import org.inspirenxe.strata.api.screen.Screen;
import org.inspirenxe.strata.api.screen.ScreenHandle;
import org.inspirenxe.strata.api.text.Text;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.xalcon.energyconverters.client.ScreenTexts.AQUA;
import static net.xalcon.energyconverters.client.ScreenTexts.GRAY;
import static net.xalcon.energyconverters.client.ScreenTexts.GREEN;
import static net.xalcon.energyconverters.client.ScreenTexts.RED;
import static net.xalcon.energyconverters.client.ScreenTexts.WHITE;
import static net.xalcon.energyconverters.client.ScreenTexts.number;
import static net.xalcon.energyconverters.client.ScreenTexts.stretched;
import static net.xalcon.energyconverters.client.ScreenTexts.tr;

/**
 * A converter's screen: what it is doing (or why not), its rate and limit, its conversion, its bridge, and each of its six sides (what is
 * there, what that block holds or asks for, and what went through that side). It asks the server twice a second while open.
 */
public final class ConverterScreen implements Screen {
    private static final float WIDTH = 380f;
    private static final int SIDES = 6;

    // The screen showing, which the server's answers go to
    private static @Nullable ConverterScreen showing;

    private final BlockPos pos;
    private @Nullable Subscription updates;
    private @Nullable Label status, conversion, room, demand, bridge, bridgeFlow;
    private @Nullable ProgressBar bridgeBar;
    private final Label[] sideNames = new Label[SIDES];
    private final Label[] sideDetails = new Label[SIDES];

    public ConverterScreen(BlockPos pos) {
        this.pos = pos;
    }

    /**
     * Shows the server's answer, if the screen of that converter is open.
     */
    static void receive(ConverterStats stats) {
        ConverterScreen screen = showing;
        if (screen == null || !screen.pos.equals(stats.pos())) {
            return;
        }
        if (!stats.present()) {
            ScreenTexts.closeScreen();
            return;
        }
        screen.show(stats);
    }

    @Override
    public Text title() {
        return Text.of(I18n.get("gui.energyconverters.converter.title"));
    }

    @Override
    public Component<?> build(ComponentFactory factory) {
        this.status = factory.label(Text.of(tr("waiting")).color(WHITE));
        this.conversion = factory.label(Text.of("")).setTextScale(0.85f);
        this.room = factory.label(Text.of("")).setTextScale(0.85f);
        this.demand = factory.label(Text.of("")).setTextScale(0.85f);
        this.bridge = factory.label(Text.of(""));
        this.bridgeBar = factory.progressBar();
        this.bridgeBar.setRange(0, 1).setValue(0);
        this.bridgeBar.setHeight(10f);
        this.bridgeFlow = factory.label(Text.of("")).setTextScale(0.85f);

        StackPanel column = factory.stackPanel().setSpacing(2f)
            .add(this.status)
            .add(this.conversion)
            .add(this.room)
            .add(this.demand)
            .add(stretched(factory.separator()))
            .add(this.bridge)
            .add(stretched(this.bridgeBar))
            .add(this.bridgeFlow)
            .add(stretched(factory.separator()))
            .add(factory.label(Text.of(tr("converter.sides")).color(WHITE)));
        for (int i = 0; i < SIDES; i++) {
            this.sideNames[i] = factory.label(Text.of(""));
            this.sideDetails[i] = factory.label(Text.of("")).setTextScale(0.85f);
            StackPanel row = factory.stackPanel().setSpacing(1f).add(this.sideNames[i]).add(this.sideDetails[i]);
            row.setMargin(0f, 2f, 0f, 0f);
            column.add(row);
        }
        column.add(stretched(factory.separator()));
        column.add(factory.button(Text.of(I18n.get("gui.done"))).setAlignment(HorizontalAlignment.CENTER, VerticalAlignment.TOP)
            .onEvent(Button.PRESSED, event -> ScreenTexts.closeScreen()));

        Window window = factory.window(this.title())
            .setMovable(false)
            .setResizable(false)
            .setCollapsible(false)
            .setMaximizable(false)
            .add(stretched(column.setMargin(4f)))
            .setWidth(WIDTH)
            .setAnchor(Anchor.CENTER);
        return factory.anchorPanel().add(ScreenTexts.closesScreen(window)).setAnchor(Anchor.FILL);
    }

    @Override
    public void opened(ScreenHandle handle) {
        showing = this;
        this.request();
        this.updates = handle.every(ScreenTexts.UPDATE_MILLIS, this::request);
    }

    @Override
    public void closed() {
        if (this.updates != null) {
            this.updates.unsubscribe();
            this.updates = null;
        }
        if (showing == this) {
            showing = null;
        }
    }

    private void request() {
        ClientPacketDistributor.sendToServer(new ModNetwork.RequestConverterStats(this.pos));
    }

    private void show(ConverterStats stats) {
        if (this.status == null || this.conversion == null || this.room == null || this.demand == null || this.bridge == null
            || this.bridgeBar == null || this.bridgeFlow == null) {
            return;
        }
        BridgeStats.Converter converter = stats.converter();
        BridgeStats.Kind kind = converter.kind();
        String unit = kind.unit();
        ConverterStats.Bridge bridge = stats.bridge();

        String name = ScreenTexts.name(converter);
        ScreenTexts.Status status = ScreenTexts.status(converter, bridge != null, bridge == null ? 0 : bridge.stored(),
            bridge == null ? 0 : bridge.capacity(), stats.buildcraft());
        this.status.setText(Text.of(name + ": " + status.text()).color(status.color()));

        // What it converts, and how much it could move
        this.conversion.setText(Text.of(tr(kind.producer() ? "converter.conversion_out" : "converter.conversion_in", unit,
            number(stats.conversion()), number(stats.conversionLoss()))).color(GRAY));
        if (bridge == null) {
            this.room.setText(Text.of(""));
        } else {
            String limit = converter.maxRate() < 0 ? tr("converter.no_limit") : tr("converter.limit", number(converter.maxRate()), unit);
            this.room.setText(Text.of(tr(kind.producer() ? "converter.can_give" : "converter.can_take", number(stats.room()), unit) + " "
                + limit).color(GRAY));
        }
        List<String> demand = new ArrayList<>();
        if (kind.producer() && converter.targets() >= 0) {
            demand.add(tr("converter.targets", converter.targets()));
        }
        if (converter.requested() >= 0) {
            demand.add(tr(kind.producer() ? "converter.receivers_ask" : "converter.asks", number(converter.requested()), unit));
        }
        this.demand.setText(Text.of(String.join(", ", demand)).color(GRAY));

        // Its bridge
        if (bridge == null) {
            this.bridge.setText(Text.of(tr("converter.no_bridge")).color(RED));
            this.bridgeBar.setValue(0).setText(Text.of(""));
            this.bridgeFlow.setText(Text.of(""));
        } else {
            double fill = bridge.capacity() <= 0 ? 0 : bridge.stored() / bridge.capacity();
            this.bridge.setText(Text.of(tr("converter.bridge", ScreenTexts.side(converter.side().getOpposite()), number(bridge.stored()),
                number(bridge.capacity()))).color(WHITE));
            this.bridgeBar.setValue(Math.max(0, Math.min(1, fill))).setText(Text.of(String.format(Locale.ROOT, "%.0f%%", fill * 100)));
            this.bridgeFlow.setText(Text.of(tr("bridge.flow", number(bridge.inputRate()), number(bridge.outputRate())))
                .color(bridge.inputRate() > 0 || bridge.outputRate() > 0 ? GREEN : GRAY));
        }

        // Its sides
        for (int i = 0; i < SIDES && i < stats.neighbours().size(); i++) {
            ConverterStats.Neighbour neighbour = stats.neighbours().get(i);
            String block = switch (neighbour.role()) {
                case UNLOADED -> tr("converter.side.unloaded");
                case AIR -> tr("converter.side.nothing");
                default -> ScreenTexts.blockName(neighbour.block());
            };
            this.sideNames[i].setText(Text.of(ScreenTexts.side(neighbour.side()) + ": " + block).color(WHITE));
            this.sideDetails[i].setText(this.detail(neighbour, converter, stats));
        }
    }

    /**
     * What is on a side: what it offers each power system, and what went through that side.
     */
    private Text detail(ConverterStats.Neighbour neighbour, BridgeStats.Converter converter, ConverterStats stats) {
        String unit = converter.kind().unit();
        String through = neighbour.rate() > 0
            ? tr(converter.kind().producer() ? "converter.side.given" : "converter.side.taken", number(neighbour.rate()), unit)
            : "";
        switch (neighbour.role()) {
            case UNLOADED, AIR -> {
                return Text.of(tr("converter.side.no_power") + through).color(GRAY);
            }
            case BRIDGE -> {
                boolean own = stats.bridge() != null && neighbour.side() == converter.side().getOpposite();
                return Text.of(tr(own ? "converter.side.own_bridge" : "converter.side.other_bridge")).color(own ? AQUA : GRAY);
            }
            case CONVERTER -> {
                return Text.of(tr("converter.side.converter")).color(GRAY);
            }
            default -> {
            }
        }
        List<String> parts = new ArrayList<>();
        if (neighbour.energy()) {
            parts.add(tr("converter.side.energy", number(neighbour.energyAmount()), number(neighbour.energyCapacity())));
        }
        if (neighbour.mjReceiver()) {
            parts.add(tr("converter.side.mj_receiver", number(neighbour.mjRequested())));
        } else if (neighbour.mjConnector()) {
            parts.add(tr("converter.side.mj_connector"));
        }
        if (parts.isEmpty()) {
            parts.add(tr("converter.side.no_power"));
        }
        // Whether it fits this converter's power system
        boolean fits = converter.kind().mj() ? neighbour.mjReceiver() || neighbour.mjConnector() : neighbour.energy();
        int color = neighbour.rate() > 0 ? GREEN : fits ? WHITE : GRAY;
        String text = String.join(", ", parts) + through;
        if (!fits && (neighbour.energy() || neighbour.mjConnector())) {
            text += tr(converter.kind().mj() ? "converter.side.not_mj" : "converter.side.not_energy");
        }
        return Text.of(text).color(color);
    }
}
