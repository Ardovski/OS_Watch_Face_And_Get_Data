import React, { useState, useEffect } from 'react';
import {
  SafeAreaView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
  NativeModules,
  Image,
  Alert,
} from 'react-native';
import { launchImageLibrary } from 'react-native-image-picker';

const WearConnectivity = NativeModules.WearConnectivity;

function App(): React.JSX.Element {
  const [text, setText] = useState('Hello Watch');
  const [selectedImage, setSelectedImage] = useState<string | null>(null);
  const [isModuleAvailable, setIsModuleAvailable] = useState(true);
  const [portfolioValue, setPortfolioValue] = useState<string>('Loading...');

  useEffect(() => {
    if (!WearConnectivity) {
      setIsModuleAvailable(false);
      Alert.alert('Warning', 'WearConnectivity module not available. Make sure Google Play Services is installed.');
    }
  }, []);

  // --- API INTEGRATION ---
  useEffect(() => {
    let intervalId: NodeJS.Timeout;

    const fetchData = async () => {
      try {
        const response = await fetch('http://100.98.71.49:8000/api/paper/portfolio');
        const json = await response.json();

        if (json.success && json.data) {
          const totalValue = json.data.total_value?.toString() || "0.00";
          const dailyPnl = json.data.daily_pnl?.toString() || "0.00";
          const openPositions = json.data.open_positions_count?.toString() || "0";

          setPortfolioValue(`${totalValue} (PnL: ${dailyPnl})`);

          // Send to watch automatically
          if (WearConnectivity) {
            const payload = JSON.stringify({
              total_value: totalValue,
              daily_pnl: dailyPnl,
              open_positions: openPositions
            });

            console.log(`Sending dashboard data: ${payload}`);
            // Send as a JSON string to specific path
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

  const sendData = async (color: number) => {
    if (!WearConnectivity) {
      Alert.alert('Error', 'WearConnectivity module not available');
      return;
    }
    try {
      await WearConnectivity.sendMessage('/custom_data', text, color);
      Alert.alert('Success', 'Data sent to watch!');
    } catch (e: any) {
      Alert.alert('Error', 'Failed to send: ' + (e?.message || e));
    }
  };

  const pickImage = async () => {
    const result = await launchImageLibrary({ mediaType: 'photo', quality: 0.5 });
    if (result.assets && result.assets.length > 0) {
      const uri = result.assets[0].uri;
      if (uri) {
        setSelectedImage(uri);
        if (!WearConnectivity) {
          Alert.alert('Error', 'WearConnectivity module not available');
          return;
        }
        try {
          await WearConnectivity.sendImage('/custom_data', uri);
          Alert.alert('Success', 'Image sent to watch!');
        } catch (e: any) {
          Alert.alert('Error', 'Failed to send image: ' + (e?.message || e));
        }
      }
    }
  };

  return (
    <SafeAreaView style={styles.container}>
      <Text style={styles.title}>Watch Face Controller</Text>

      <Text style={[styles.label, { textAlign: 'center', color: '#4caf50', marginBottom: 20 }]}>
        Live Portfolio Value: {portfolioValue}
      </Text>

      {!isModuleAvailable && (
        <Text style={styles.warning}>⚠️ Native module not available</Text>
      )}

      <View style={styles.section}>
        <Text style={styles.label}>Custom Text:</Text>
        <TextInput
          style={styles.input}
          value={text}
          onChangeText={setText}
          placeholder="Enter text for watch face"
          placeholderTextColor="#666"
        />
        <TouchableOpacity style={[styles.button, { marginTop: 10, backgroundColor: '#444' }]} onPress={() => {
          WearConnectivity.checkConnection()
            .then((res: string) => Alert.alert('Connection Status', res))
            .catch((err: any) => Alert.alert('Error', err.message));
        }}>
          <Text style={styles.btnText}>Check Connection</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.section}>
        <Text style={styles.label}>Choose Color & Send:</Text>
        <View style={styles.row}>
          <TouchableOpacity style={[styles.colorBtn, { backgroundColor: 'cyan' }]} onPress={() => sendData(-16711681)} />
          <TouchableOpacity style={[styles.colorBtn, { backgroundColor: 'red' }]} onPress={() => sendData(-65536)} />
          <TouchableOpacity style={[styles.colorBtn, { backgroundColor: 'green' }]} onPress={() => sendData(-16711936)} />
          <TouchableOpacity style={[styles.colorBtn, { backgroundColor: 'yellow' }]} onPress={() => sendData(-256)} />
        </View>
      </View>

      <View style={styles.section}>
        <Text style={styles.label}>Background Image:</Text>
        <TouchableOpacity style={styles.button} onPress={pickImage}>
          <Text style={styles.btnText}>Pick Image from Gallery</Text>
        </TouchableOpacity>
        {selectedImage && <Image source={{ uri: selectedImage }} style={styles.preview} />}
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, padding: 20, backgroundColor: '#1a1a2e' },
  title: { fontSize: 24, fontWeight: 'bold', color: 'white', marginBottom: 20, textAlign: 'center' },
  warning: { color: '#ff6b6b', textAlign: 'center', marginBottom: 20 },
  section: { marginBottom: 30 },
  label: { color: '#ccc', marginBottom: 10, fontSize: 16 },
  input: { backgroundColor: '#333', color: 'white', padding: 15, borderRadius: 10, fontSize: 16 },
  row: { flexDirection: 'row', justifyContent: 'space-around' },
  colorBtn: { width: 60, height: 60, borderRadius: 30, borderWidth: 2, borderColor: '#fff' },
  button: { backgroundColor: '#0f3460', padding: 15, borderRadius: 10, alignItems: 'center' },
  btnText: { color: 'cyan', fontWeight: 'bold', fontSize: 16 },
  preview: { width: '100%', height: 200, marginTop: 20, borderRadius: 10, resizeMode: 'cover' }
});

export default App;
