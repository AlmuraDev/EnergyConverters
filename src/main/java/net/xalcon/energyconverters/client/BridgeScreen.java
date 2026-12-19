package net.xalcon.energyconverters.client;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.xalcon.energyconverters.common.network.BridgeStats;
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

import java.util.List;
import java.util.Locale;

import static net.xalcon.energyconverters.client.ScreenTexts.GRAY;
import static net.xalcon.energyconverters.client.ScreenTexts.GREEN;
import static net.xalcon.energyconverters.client.ScreenTexts.WHITE;
import static net.xalcon.energyconverters.client.ScreenTexts.YELLOW;
import static net.xalcon.energyconverters.client.ScreenTexts.number;
import static net.xalcon.energyconverters.client.ScreenTexts.stretched;
import static net.xalcon.energyconverters.client.ScreenTexts.tr;

/**
 * An energy bridge's screen: what it holds, what comes in and goes out a tick, and for each converter next to it what it moves and, when
 * it moves nothing, why. It asks the server twice a second while open.
 */
public final class BridgeScreen implements Screen {
    private static final float WIDTH = 360f;
    private static final int SIDES = 6;

    // The screen showing, which the server's answers go to
    private static @Nullable BridgeScreen showing;

    private final BlockPos pos;
    private @Nullable Subscription updates;
    private @Nullable Label stored, flow, factors, none;
    private @Nullable ProgressBar storedBar;
    private final Label[] names = new Label[SIDES];
    private final Label[] details = new Label[SIDES];
    private final StackPanel[] rows = new StackPanel[SIDES];

    public BridgeScreen(BlockPos pos) {
        this.pos = pos;
    }

    /**
     * Shows the server's answer, if the screen of that bridge is open.
     */
    static void receive(BridgeStats stats) {
        BridgeScreen screen = showing;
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
        return Text.of(I18n.get("block.energyconverters.energy_bridge"));
    }

    @Override
    public Component<?> build(ComponentFactory factory) {
        this.stored = factory.label(Text.of(tr("waiting")).color(WHITE));
        this.storedBar = factory.progressBar();
        this.storedBar.setRange(0, 1).setValue(0);
        this.storedBar.setHeight(10f);
        this.flow = factory.label(Text.of(""));
        this.factors = factory.label(Text.of("")).setTextScale(0.8f);
        this.none = factory.label(Text.of(tr("bridge.no_converters")).color(YELLOW)).setVisible(false);

        StackPanel column = factory.stackPanel().setSpacing(2f)
            .add(this.stored)
            .add(stretched(this.storedBar))
            .add(this.flow)
            .add(this.factors)
            .add(stretched(factory.separator()))
            .add(this.none);
        for (int i = 0; i < SIDES; i++) {
            this.names[i] = factory.label(Text.of(""));
            this.details[i] = factory.label(Text.of("")).setTextScale(0.85f);
            this.rows[i] = factory.stackPanel().setSpacing(1f).add(this.names[i]).add(this.details[i]);
            this.rows[i].setMargin(0f, 2f, 0f, 0f);
            this.rows[i].setVisible(false);
            column.add(this.rows[i]);
        }
        column.add(stretched(factory.separator()));
        column.add(factory.label(Text.of(tr("bridge.hint")).color(GRAY)).setTextScale(0.8f));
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
        ClientPacketDistributor.sendToServer(new ModNetwork.RequestBridgeStats(this.pos));
    }

    private void show(BridgeStats stats) {
        if (this.stored == null || this.storedBar == null || this.flow == null || this.factors == null || this.none == null) {
            return;
        }
        double fill = stats.capacity() <= 0 ? 0 : stats.stored() / stats.capacity();
        this.stored.setText(Text.of(tr("bridge.stored", number(stats.stored()), number(stats.capacity()))).color(WHITE));
        this.storedBar.setValue(Math.max(0, Math.min(1, fill))).setText(Text.of(String.format(Locale.ROOT, "%.0f%%", fill * 100)));
        this.flow.setText(Text.of(tr("bridge.flow", number(stats.inputRate()), number(stats.outputRate())))
            .color(stats.inputRate() > 0 || stats.outputRate() > 0 ? GREEN : GRAY));
        this.factors.setText(Text.of(tr("bridge.factors", number(stats.feConversion()), number(stats.mjConversion()),
            number(stats.conversionLoss()))).color(GRAY));

        List<BridgeStats.Converter> converters = stats.converters();
        this.none.setVisible(converters.isEmpty());
        for (int i = 0; i < SIDES; i++) {
            if (i >= converters.size()) {
                this.rows[i].setVisible(false);
                continue;
            }
            BridgeStats.Converter converter = converters.get(i);
            this.names[i].setText(Text.of(ScreenTexts.side(converter.side()) + ": " + ScreenTexts.name(converter)).color(WHITE));
            ScreenTexts.Status status = ScreenTexts.status(converter, true, stats.stored(), stats.capacity(), stats.buildcraft());
            this.details[i].setText(Text.of(status.text()).color(status.color()));
            this.rows[i].setVisible(true);
        }
    }
}
