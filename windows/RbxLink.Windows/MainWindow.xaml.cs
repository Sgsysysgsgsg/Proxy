using System.Windows;
using System.Windows.Media;

namespace RbxLink.Windows;

public partial class MainWindow : Window
{
    private bool _connecting;

    public MainWindow()
    {
        InitializeComponent();
    }

    private void ConnectButton_Click(object sender, RoutedEventArgs e)
    {
        // Deliberately do not fake a connected state. The Windows WARP data-plane
        // adapter (Wintun + native MASQUE runtime) must be integrated before enabling it.
        if (_connecting) return;
        StatusText.Text = "Windows tunnel engine is not integrated yet";
        StatusText.Foreground = new SolidColorBrush(Color.FromRgb(255, 135, 152));
    }
}
