using System.Drawing.Drawing2D;

namespace ProxyDesktop;

internal sealed class MainForm : Form
{
    private readonly System.Windows.Forms.Timer pulseTimer = new() { Interval = 30 };
    private readonly Button connectButton = new();
    private readonly Label statusLabel = new();
    private readonly Label detailLabel = new();
    private readonly Panel statusDot = new();
    private bool connected;
    private float pulse;

    public MainForm()
    {
        Text = "Proxy";
        StartPosition = FormStartPosition.CenterScreen;
        ClientSize = new Size(440, 520);
        MinimumSize = new Size(440, 520);
        MaximumSize = new Size(440, 520);
        FormBorderStyle = FormBorderStyle.FixedSingle;
        MaximizeBox = false;
        BackColor = Color.FromArgb(12, 14, 22);
        ForeColor = Color.White;
        DoubleBuffered = true;

        var brand = new Label
        {
            Text = "PROXY",
            Font = new Font("Segoe UI Semibold", 13, FontStyle.Bold),
            ForeColor = Color.FromArgb(224, 229, 244),
            AutoSize = true,
            Location = new Point(28, 25)
        };
        Controls.Add(brand);

        var version = new Label
        {
            Text = "DESKTOP PREVIEW",
            Font = new Font("Segoe UI", 8, FontStyle.Bold),
            ForeColor = Color.FromArgb(126, 139, 165),
            AutoSize = true,
            Location = new Point(28, 54)
        };
        Controls.Add(version);

        var orb = new Panel
        {
            Location = new Point(135, 105),
            Size = new Size(170, 170),
            BackColor = Color.FromArgb(20, 26, 40)
        };
        orb.Paint += (_, e) =>
        {
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            var glow = connected ? Color.FromArgb(65, 55, 205, 150) : Color.FromArgb(45, 90, 120, 180);
            using var brush = new SolidBrush(glow);
            var inset = 15 + (int)(pulse * 8);
            e.Graphics.FillEllipse(brush, inset, inset, 170 - inset * 2, 170 - inset * 2);
            using var pen = new Pen(connected ? Color.FromArgb(90, 220, 170) : Color.FromArgb(94, 120, 160), 2);
            e.Graphics.DrawEllipse(pen, 20, 20, 130, 130);
            using var inner = new SolidBrush(connected ? Color.FromArgb(32, 90, 72) : Color.FromArgb(30, 42, 65));
            e.Graphics.FillEllipse(inner, 34, 34, 102, 102);
            using var font = new Font("Segoe UI", 34, FontStyle.Bold);
            var glyph = connected ? "✓" : "↗";
            var size = e.Graphics.MeasureString(glyph, font);
            using var textBrush = new SolidBrush(connected ? Color.FromArgb(125, 245, 195) : Color.FromArgb(175, 195, 230));
            e.Graphics.DrawString(glyph, font, textBrush, (170 - size.Width) / 2, (170 - size.Height) / 2 - 2);
        };
        Controls.Add(orb);

        statusLabel.Text = "Ready to connect";
        statusLabel.Font = new Font("Segoe UI Semibold", 20, FontStyle.Bold);
        statusLabel.ForeColor = Color.FromArgb(238, 242, 250);
        statusLabel.TextAlign = ContentAlignment.MiddleCenter;
        statusLabel.Location = new Point(35, 295);
        statusLabel.Size = new Size(370, 38);
        Controls.Add(statusLabel);

        detailLabel.Text = "One button. A clean, lightweight desktop experience.";
        detailLabel.Font = new Font("Segoe UI", 9.5f);
        detailLabel.ForeColor = Color.FromArgb(137, 150, 176);
        detailLabel.TextAlign = ContentAlignment.MiddleCenter;
        detailLabel.Location = new Point(35, 337);
        detailLabel.Size = new Size(370, 28);
        Controls.Add(detailLabel);

        connectButton.Text = "Connect";
        connectButton.Font = new Font("Segoe UI Semibold", 12, FontStyle.Bold);
        connectButton.ForeColor = Color.White;
        connectButton.BackColor = Color.FromArgb(83, 105, 235);
        connectButton.FlatStyle = FlatStyle.Flat;
        connectButton.FlatAppearance.BorderSize = 0;
        connectButton.Location = new Point(65, 395);
        connectButton.Size = new Size(310, 58);
        connectButton.Cursor = Cursors.Hand;
        connectButton.Click += (_, _) => TogglePreview();
        Controls.Add(connectButton);

        statusDot.Size = new Size(7, 7);
        statusDot.Location = new Point(164, 477);
        statusDot.BackColor = Color.FromArgb(105, 119, 145);
        Controls.Add(statusDot);

        var footer = new Label
        {
            Text = "Connection UI preview • VPN engine not connected",
            Font = new Font("Segoe UI", 8),
            ForeColor = Color.FromArgb(105, 119, 145),
            AutoSize = true,
            Location = new Point(178, 472)
        };
        Controls.Add(footer);

        pulseTimer.Tick += (_, _) =>
        {
            pulse += 0.045f;
            if (pulse > 1) pulse = 0;
            orb.Invalidate();
        };
        pulseTimer.Start();
    }

    private void TogglePreview()
    {
        connected = !connected;
        statusLabel.Text = connected ? "Connected" : "Ready to connect";
        detailLabel.Text = connected
            ? "Preview state only — network tunnel is not active."
            : "One button. A clean, lightweight desktop experience.";
        connectButton.Text = connected ? "Disconnect" : "Connect";
        connectButton.BackColor = connected
            ? Color.FromArgb(35, 145, 112)
            : Color.FromArgb(83, 105, 235);
        statusDot.BackColor = connected
            ? Color.FromArgb(88, 220, 160)
            : Color.FromArgb(105, 119, 145);
    }

    protected override void Dispose(bool disposing)
    {
        if (disposing) pulseTimer.Dispose();
        base.Dispose(disposing);
    }
}
