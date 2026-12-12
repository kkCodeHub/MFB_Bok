/*
 * 2005-2010
 */
package se.swedsoft.bookkeeping.gui;


import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * A fixed, non-interactive label showing the current company's logo in the
 * top left corner of the main desktop pane. It is placed on a layer below
 * the internal frames so that it never overlaps or interferes with them.
 */
public class SSDesktopLogoPanel extends JLabel {
    private static final Logger LOG = LoggerFactory.getLogger(SSDesktopLogoPanel.class);

    // Maximum width/height of the scaled logo image, in pixels.
    private static final int MAX_SIZE = 200;

    // Distance from the top and left edges of the desktop pane, in pixels.
    private static final int PADDING = 10;

    // Color and thickness of the border drawn around the logo.
    private static final Color BORDER_COLOR = Color.BLACK;
    private static final int BORDER_THICKNESS = 2;

    public SSDesktopLogoPanel() {
        setFocusable(false);
        setOpaque(false);
        setBorder(BorderFactory.createLineBorder(BORDER_COLOR, BORDER_THICKNESS));

        updateLogo(SSCompanyYearContext.getCurrentCompany());

        SSCompanyYearContext.addPropertyChangeListener("COMPANY",
                evt -> updateLogo((SSNewCompany) evt.getNewValue()));
    }

    /**
     * Loads, scales and displays the logo for the given company, or hides
     * this panel if the company has no logo set.
     *
     * @param pCompany The currently open company, may be null.
     */
    private void updateLogo(SSNewCompany pCompany) {
        if (pCompany == null) {
            setIcon(null);
            setVisible(false);
            return;
        }

        Optional<Image> iImage = pCompany.getLogoImage();

        if (!iImage.isPresent()) {
            setIcon(null);
            setVisible(false);
            return;
        }

        try {
            Image iScaled = scale(iImage.get());
            setIcon(new ImageIcon(iScaled));
            setSize(getPreferredSize());
            setLocation(PADDING, PADDING);
            setVisible(true);
        } catch (RuntimeException e) {
            LOG.error("Unexpected error while loading company logo", e);
            setIcon(null);
            setVisible(false);
        }
    }

    /**
     * Scales the given image proportionally so that its longest side is at
     * most {@link #MAX_SIZE} pixels.
     *
     * @param pImage The source image.
     * @return The scaled image.
     */
    private Image scale(Image pImage) {
        int iWidth = pImage.getWidth(null);
        int iHeight = pImage.getHeight(null);

        if (iWidth <= 0 || iHeight <= 0) {
            return pImage;
        }

        double iScale = Math.min(1.0, (double) MAX_SIZE / Math.max(iWidth, iHeight));

        int iScaledWidth = Math.max(1, (int) Math.round(iWidth * iScale));
        int iScaledHeight = Math.max(1, (int) Math.round(iHeight * iScale));

        BufferedImage iScaled = new BufferedImage(iScaledWidth, iScaledHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D iGraphics = iScaled.createGraphics();
        try {
            iGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            iGraphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            iGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            iGraphics.drawImage(pImage, 0, 0, iScaledWidth, iScaledHeight, null);
        } finally {
            iGraphics.dispose();
        }

        return iScaled;
    }
}
