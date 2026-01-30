import React, { useEffect, useState } from 'react';
import {
  SafeAreaView,
  StyleSheet,
  Text,
  View,
  TouchableOpacity,
  ScrollView,
  Alert,
  Platform,
  NativeModules,
  Dimensions,
  StatusBar
} from 'react-native';
import { launchImageLibrary } from 'react-native-image-picker';

const { WearConnectivity } = NativeModules;
const { width } = Dimensions.get('window');

function App(): React.JSX.Element {
  const [portfolioValue, setPortfolioValue] = useState<string>('Loading...');
  const [dailyPnl, setDailyPnl] = useState<string>('0.00');
  const [openPositions, setOpenPositions] = useState<string>('0');
  const [watchStatus, setWatchStatus] = useState<string>('Checking...');
  const [isConnected, setIsConnected] = useState<boolean>(false);

  // --- API INTEGRATION ---
  useEffect(() => {
    let intervalId: NodeJS.Timeout;

    const fetchData = async () => {
      try {
        const response = await fetch('http://100.98.71.49:8000/api/paper/portfolio');
        const json = await response.json();

        if (json.success && json.data) {
          const val = json.data.total_value?.toString() || "0.00";
          const pnl = json.data.daily_pnl?.toString() || "0.00";
          const pos = json.data.open_positions_count?.toString() || "0";

          setPortfolioValue(val);
          setDailyPnl(pnl);
          setOpenPositions(pos);

          // Send to watch automatically if connected
          if (WearConnectivity) {
            const payload = JSON.stringify({
              total_value: val,
              daily_pnl: pnl,
              open_positions: pos
            });
            WearConnectivity.sendMessage('/dashboard_data', payload, -1);
          }
        }
      } catch (error) {
        console.error('API Error:', error);
      }
    };

    // Fetch immediately then every 5 seconds
    fetchData();
    intervalId = setInterval(fetchData, 5000);

    return () => clearInterval(intervalId);
  }, []);

  // --- CHECK CONNECTION ---
  const checkConnection = () => {
    if (WearConnectivity && WearConnectivity.checkConnection) {
      WearConnectivity.checkConnection().then((result: string) => {
        if (result.includes("No connected")) {
          setWatchStatus("Disconnected");
          setIsConnected(false);
        } else {
          setWatchStatus("Connected");
          setIsConnected(true);
        }
      }).catch((e: any) => {
        setWatchStatus("Error");
        setIsConnected(false);
      });
    } else {
      setWatchStatus("Module Not Found");
    }
  };

  useEffect(() => {
    checkConnection();
    const conInterval = setInterval(checkConnection, 10000); // Check every 10s
    return () => clearInterval(conInterval);
  }, []);

  // --- IMAGE PICKER ---
  const pickImage = () => {
    launchImageLibrary({ mediaType: 'photo', quality: 0.8 }, (response) => {
      if (response.didCancel) return;
      if (response.errorCode) {
        Alert.alert('Error', response.errorMessage);
        return;
      }
      if (response.assets && response.assets.length > 0) {
        const asset = response.assets[0];
        if (asset.uri && WearConnectivity) {
          WearConnectivity.sendImage('/custom_data', asset.uri)
            .then((msg: string) => Alert.alert('Success', 'Background sent to watch!'))
            .catch((err: any) => Alert.alert('Error', err.message));
        }
      }
    });
  };

  const isPositivePnl = !dailyPnl.startsWith('-');

  return (
    <SafeAreaView style={styles.container}>
      <StatusBar barStyle="light-content" backgroundColor="#121212" />

      <ScrollView contentContainerStyle={styles.scrollContent}>
        <View style={styles.header}>
          <Text style={styles.headerTitle}>Watch Controller</Text>
          <View style={[styles.statusBadge, { backgroundColor: isConnected ? '#4CAF50' : '#F44336' }]}>
            <Text style={styles.statusText}>{watchStatus}</Text>
          </View>
        </View>

        {/* PORTFOLIO CARD */}
        <View style={styles.card}>
          <Text style={styles.cardTitle}>LIVE PORTFOLIO</Text>

          <View style={styles.row}>
            <View>
              <Text style={styles.label}>Total Value</Text>
              <Text style={styles.valueLarge}>${portfolioValue}</Text>
            </View>
          </View>

          <View style={styles.divider} />

          <View style={styles.statsRow}>
            <View style={styles.statItem}>
              <Text style={styles.label}>Daily PnL</Text>
              <Text style={[styles.valueMedium, { color: isPositivePnl ? '#4CAF50' : '#F44336' }]}>
                {isPositivePnl ? '+' : ''}{dailyPnl}
              </Text>
            </View>
            <View style={[styles.statItem, { alignItems: 'flex-end' }]}>
              <Text style={styles.label}>Open Positions</Text>
              <Text style={styles.valueMedium}>{openPositions}</Text>
            </View>
          </View>
        </View>

        {/* ACTIONS CARD */}
        <View style={styles.card}>
          <Text style={styles.cardTitle}>CUSTOMIZATION</Text>
          <Text style={styles.description}>
            Set the background image of your watch face. Dashboard data syncs automatically every 5 seconds.
          </Text>

          <TouchableOpacity style={styles.actionButton} onPress={pickImage}>
            <Text style={styles.actionButtonText}>Change Background Image</Text>
          </TouchableOpacity>
        </View>

      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#121212',
  },
  scrollContent: {
    padding: 20,
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 30,
    marginTop: 10,
  },
  headerTitle: {
    fontSize: 28,
    fontWeight: 'bold',
    color: '#FFFFFF',
    letterSpacing: 1,
  },
  statusBadge: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 16,
  },
  statusText: {
    color: 'white',
    fontWeight: 'bold',
    fontSize: 12,
    textTransform: 'uppercase',
  },
  card: {
    backgroundColor: '#1E1E1E',
    borderRadius: 20,
    padding: 24,
    marginBottom: 20,
    borderWidth: 1,
    borderColor: '#333',
  },
  cardTitle: {
    color: '#666',
    fontSize: 12,
    fontWeight: 'bold',
    marginBottom: 16,
    letterSpacing: 2,
  },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  label: {
    color: '#888',
    fontSize: 14,
    marginBottom: 4,
  },
  valueLarge: {
    color: 'white',
    fontSize: 36,
    fontWeight: 'bold',
    fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace',
  },
  divider: {
    height: 1,
    backgroundColor: '#333',
    marginVertical: 20,
  },
  statsRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  statItem: {
    flex: 1,
  },
  valueMedium: {
    color: 'white',
    fontSize: 24,
    fontWeight: '600',
    fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace',
  },
  description: {
    color: '#AAA',
    lineHeight: 22,
    marginBottom: 20,
  },
  actionButton: {
    backgroundColor: '#2196F3',
    paddingVertical: 16,
    borderRadius: 12,
    alignItems: 'center',
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.3,
    shadowRadius: 4.65,
    elevation: 8,
  },
  actionButtonText: {
    color: 'white',
    fontWeight: 'bold',
    fontSize: 16,
    letterSpacing: 0.5,
  },
});

export default App;
