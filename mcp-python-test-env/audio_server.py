import speech_recognition as sr
import sounddevice as sd
import numpy as np
import scipy.io.wavfile as wav
import io
from mcp.server.fastmcp import FastMCP

 
mcp = FastMCP("EarServer")
recognizer = sr.Recognizer()

@mcp.tool()
def listen_for_speech(duration_seconds: int = 10, language: str = "en-US") -> str:
    """
    Records audio for a specific duration and transcribes it to text.

    Args:
        duration_seconds: How long to record (default 5 seconds).
    """
    try:
        print(f"Recording for {duration_seconds} seconds...")

         
        fs = 44100   
         
        recording = sd.rec(int(duration_seconds * fs), samplerate=fs, channels=1, dtype='int16')
        sd.wait()   

        print("Processing...")

         
         
        virtual_file = io.BytesIO()
        wav.write(virtual_file, fs, recording)
        virtual_file.seek(0)  

         
        with sr.AudioFile(virtual_file) as source:
            audio_data = recognizer.record(source)  

             
            text = recognizer.recognize_google(audio_data)
            return text

    except sr.UnknownValueError:
        return "Error: Could not understand audio."
    except sr.RequestError:
        return "Error: Could not request results from transcription service."
    except Exception as e:
        return f"Error: {str(e)}"

if __name__ == "__main__":
    mcp.run()