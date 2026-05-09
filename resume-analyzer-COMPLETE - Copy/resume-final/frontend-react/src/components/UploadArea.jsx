import React, { useRef, useState } from 'react';

export default function UploadArea({ onFileSelected }) {
  const inputRef = useRef();
  const [dragOver, setDragOver] = useState(false);

  function handleFile(file) {
    if (!file) return;
    const ext = file.name.split('.').pop().toLowerCase();
    if (!['pdf', 'docx', 'txt'].includes(ext)) {
      alert('Only PDF, DOCX, and TXT files are supported.');
      return;
    }
    onFileSelected(file);
  }

  return (
    <div
      className={`upload-zone ${dragOver ? 'drag-over' : ''}`}
      onClick={() => inputRef.current.click()}
      onDragOver={(e) => { e.preventDefault(); setDragOver(true); }}
      onDragLeave={() => setDragOver(false)}
      onDrop={(e) => {
        e.preventDefault();
        setDragOver(false);
        handleFile(e.dataTransfer.files[0]);
      }}
    >
      <span className="upload-icon">📂</span>
      <p className="upload-text">Click to browse or drag & drop your resume</p>
      <p className="upload-hint">PDF · DOCX · TXT &nbsp;·&nbsp; max 10 MB</p>
      <input
        ref={inputRef}
        type="file"
        accept=".pdf,.docx,.txt"
        style={{ display:'none' }}
        onChange={(e) => handleFile(e.target.files[0])}
      />
    </div>
  );
}
